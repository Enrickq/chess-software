package software.ulpgc.chess.backend;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import software.ulpgc.chess.backend.architecture.model.*;
import software.ulpgc.chess.backend.infrastructure.adapters.http.RoomViewMapper;
import software.ulpgc.chess.backend.infrastructure.adapters.persistence.FileRoomRepository;
import software.ulpgc.chess.core.adapters.FenPositionDeserializer;
import software.ulpgc.chess.core.domain.MoveRules;
import software.ulpgc.chess.core.model.Color;
import software.ulpgc.chess.core.model.Piece;
import software.ulpgc.chess.core.model.Position;
import software.ulpgc.chess.core.model.Square;

import java.nio.file.Path;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class RoomTest {
    private static final Instant NOW = Instant.parse("2026-11-28T10:00:00Z");
    private final Player ana = new Player("Ana");
    private final Player luis = new Player("Luis");

    @Test
    void eachTransitionReturnsANewRoomAndLeavesThePreviousOneUntouched() {
        Room waiting = Room.open("id", ana, "white-hash", NOW);
        Room active = waiting.seat(luis, "black-hash");
        Room played = active.play(move(active, "e2", "e4", Optional.empty()));
        Room finished = played.resignedBy(Color.Black);

        assertEquals(RoomStatus.WAITING, waiting.status());
        assertEquals(Player.NOBODY, waiting.black());
        assertEquals(RoomStatus.ACTIVE, active.status());
        assertTrue(active.moves().isEmpty());
        assertEquals(Color.Black, played.turn());
        assertEquals(RoomStatus.WHITE_WON, finished.status());
        assertEquals(3, finished.version());
    }

    @TempDir Path directory;

    @Test
    void persistenceRoundTripKeepsHistoryPromotionsAndCredentials() {
        Position promotion = new FenPositionDeserializer()
                .deserialize("k7/4P3/8/8/8/8/8/4K3 w - - 0 1");
        Room room = new Room("id", ana, luis, RoomStatus.ACTIVE, promotion, 1, NOW, List.of(),
                new Credentials("white-hash", "black-hash"));
        Room promoted = room.play(move(room, "e7", "e8", Optional.of(Piece.WhiteKnight)));
        new FileRoomRepository(directory).save(promoted);

        assertEquals("n", new RoomViewMapper().view(promoted).moves().get(0).promotion());
        assertEquals(List.of(promoted), new FileRoomRepository(directory).findAll());
    }

    private Move move(Room room, String from, String to, Optional<Piece> promotion) {
        Position next = new MoveRules().move(room.position(), Square.of(from), Square.of(to), promotion.orElse(null));
        return new Move(room.moves().size() + 1, Square.of(from), Square.of(to), promotion,
                room.player(room.turn()), next, NOW);
    }
}
