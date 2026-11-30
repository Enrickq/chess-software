package software.ulpgc.chess.backend;

import org.junit.jupiter.api.Test;
import software.ulpgc.chess.backend.architecture.model.MoveOrder;
import software.ulpgc.chess.backend.architecture.model.Room;
import software.ulpgc.chess.backend.architecture.model.RoomStatus;
import software.ulpgc.chess.backend.architecture.model.Seat;
import software.ulpgc.chess.backend.architecture.model.TurnClaim;
import software.ulpgc.chess.backend.architecture.ports.ChessException;
import software.ulpgc.chess.backend.architecture.ports.ChessUseCases;
import software.ulpgc.chess.backend.architecture.ports.RepositoryException;
import software.ulpgc.chess.backend.architecture.ports.RoomRepository;
import software.ulpgc.chess.backend.infrastructure.BackendFactory;
import software.ulpgc.chess.core.model.Color;
import software.ulpgc.chess.core.model.Square;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;

import static org.junit.jupiter.api.Assertions.*;

class ChessRoomsTest {
    @Test
    void playersJoinPlayInTurnAndResign() {
        ChessUseCases service = BackendFactory.service(new MemoryRepository());
        Seat white = service.create("  Ana  ");
        assertEquals("Ana", white.room().white().name());
        assertEquals(RoomStatus.WAITING, white.room().status());
        assertEquals(Color.White, white.color());
        assertEquals(0, white.room().version());
        Seat black = service.join(white.room().id(), "Luis");
        assertEquals(Color.Black, black.color());
        assertEquals(RoomStatus.ACTIVE, black.room().status());
        assertNotEquals(white.token(), black.token());
        Room moved = service.move(new TurnClaim(white.room().id(), white.token(), 1), new MoveOrder("e2", "e4", null));
        assertEquals(2, moved.version());
        assertEquals(1, moved.moves().size());
        assertEquals("Ana", moved.moves().get(0).player().name());
        assertEquals(Square.of("e4"), moved.moves().get(0).to());
        Room reply = service.move(new TurnClaim(moved.id(), black.token(), 2), new MoveOrder("e7", "e5", ""));
        assertEquals(3, reply.version());
        Room resigned = service.resign(new TurnClaim(reply.id(), black.token(), 3));
        assertEquals(RoomStatus.WHITE_WON, resigned.status());
        assertEquals(4, resigned.version());
        assertEquals(resigned, service.list().get(0));
        assertKind(ChessException.Kind.CONFLICT,
                () -> service.move(new TurnClaim(reply.id(), white.token(), 4), new MoveOrder("g1", "f3", null)));
    }

    @Test
    void checkmateEndsTheGameWithAWinnerAndNoFurtherMoves() {
        ChessUseCases service = BackendFactory.service(new MemoryRepository());
        Seat white = service.create("Ana");
        Seat black = service.join(white.room().id(), "Luis");
        String id = white.room().id();
        service.move(new TurnClaim(id, white.token(), 1), new MoveOrder("f2", "f3", null));
        service.move(new TurnClaim(id, black.token(), 2), new MoveOrder("e7", "e5", null));
        service.move(new TurnClaim(id, white.token(), 3), new MoveOrder("g2", "g4", null));
        Room mate = service.move(new TurnClaim(id, black.token(), 4), new MoveOrder("d8", "h4", null));
        assertEquals(RoomStatus.BLACK_WON, mate.status());
        assertEquals(4, mate.moves().size());
        assertKind(ChessException.Kind.CONFLICT,
                () -> service.move(new TurnClaim(id, white.token(), 5), new MoveOrder("a2", "a3", null)));
    }

    @Test
    void rejectsSpectatorsWrongTurnStaleVersionAndIllegalMovementWithoutChangingState() {
        ChessUseCases service = BackendFactory.service(new MemoryRepository());
        Seat white = service.create("Ana");
        Seat black = service.join(white.room().id(), "Luis");
        String id = white.room().id();
        assertKind(ChessException.Kind.FORBIDDEN, () -> service.move(new TurnClaim(id, "unknown", 1), new MoveOrder("e2", "e4", null)));
        assertKind(ChessException.Kind.FORBIDDEN, () -> service.resign(new TurnClaim(id, null, 1)));
        assertKind(ChessException.Kind.CONFLICT, () -> service.move(new TurnClaim(id, black.token(), 1), new MoveOrder("e7", "e5", null)));
        assertKind(ChessException.Kind.CONFLICT, () -> service.move(new TurnClaim(id, white.token(), 0), new MoveOrder("e2", "e4", null)));
        assertKind(ChessException.Kind.INVALID, () -> service.move(new TurnClaim(id, white.token(), 1), new MoveOrder("e2", "e5", null)));
        assertKind(ChessException.Kind.INVALID, () -> service.move(new TurnClaim(id, white.token(), 1), new MoveOrder("none", "e5", null)));
        assertKind(ChessException.Kind.INVALID, () -> service.move(new TurnClaim(id, white.token(), 1), new MoveOrder("e2", "e4", "k")));
        assertEquals(black.room(), service.get(id));
    }

    @Test
    void failedStorageDoesNotPublishCreateJoinMoveOrResign() {
        MemoryRepository repository = new MemoryRepository();
        ChessUseCases service = BackendFactory.service(repository);
        repository.fail = true;
        assertThrows(RepositoryException.class, () -> service.create("Ana"));
        assertTrue(service.list().isEmpty());
        repository.fail = false;
        Seat white = service.create("Ana");
        repository.fail = true;
        assertThrows(RepositoryException.class, () -> service.join(white.room().id(), "Luis"));
        assertEquals(white.room(), service.get(white.room().id()));
        repository.fail = false;
        Seat black = service.join(white.room().id(), "Luis");
        repository.fail = true;
        assertThrows(RepositoryException.class, () -> service.move(new TurnClaim(white.room().id(), white.token(), 1), new MoveOrder("e2", "e4", null)));
        assertEquals(black.room(), service.get(white.room().id()));
        assertThrows(RepositoryException.class, () -> service.resign(new TurnClaim(white.room().id(), white.token(), 1)));
        assertEquals(black.room(), service.get(white.room().id()));
    }

    @Test
    void onlyOneConcurrentPlayerCanTakeTheBlackSeat() throws Exception {
        ChessUseCases service = BackendFactory.service(new MemoryRepository());
        Seat white = service.create("Ana");
        var pool = Executors.newFixedThreadPool(2);
        CountDownLatch start = new CountDownLatch(1);
        try {
            Callable<Boolean> first = () -> tryJoin(service, white.room().id(), "Luis", start);
            Callable<Boolean> second = () -> tryJoin(service, white.room().id(), "María", start);
            var one = pool.submit(first);
            var two = pool.submit(second);
            start.countDown();
            assertNotEquals(one.get(), two.get());
            assertEquals(1, service.get(white.room().id()).version());
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void rejectsInvalidNamesMissingRoomsAndDuplicateSeats() {
        ChessUseCases service = BackendFactory.service(new MemoryRepository());
        for (String name : List.of("", " ", "a".repeat(41), "A\nB"))
            assertKind(ChessException.Kind.INVALID, () -> service.create(name));
        assertKind(ChessException.Kind.INVALID, () -> service.create(null));
        assertKind(ChessException.Kind.NOT_FOUND, () -> service.get("missing"));
        Seat white = service.create("Ana");
        assertKind(ChessException.Kind.CONFLICT, () -> service.join(white.room().id(), "ana"));
        assertKind(ChessException.Kind.CONFLICT, () -> service.resign(new TurnClaim(white.room().id(), white.token(), 0)));
        service.join(white.room().id(), "Luis");
        assertKind(ChessException.Kind.CONFLICT, () -> service.join(white.room().id(), "Pedro"));
    }

    private boolean tryJoin(ChessUseCases service, String id, String player, CountDownLatch start) throws Exception {
        start.await();
        try { service.join(id, player); return true; }
        catch (ChessException exception) { assertEquals(ChessException.Kind.CONFLICT, exception.kind()); return false; }
    }

    private void assertKind(ChessException.Kind kind, org.junit.jupiter.api.function.Executable action) {
        assertEquals(kind, assertThrows(ChessException.class, action).kind());
    }

    static final class MemoryRepository implements RoomRepository {
        private final Map<String, Room> rooms = new LinkedHashMap<>();
        boolean fail;

        @Override public List<Room> findAll() { return List.copyOf(rooms.values()); }
        @Override public void save(Room room) {
            if (fail) throw new RepositoryException("Simulated disk failure", new IOException("Full disk"));
            rooms.put(room.id(), room);
        }
    }
}
