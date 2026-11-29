package software.ulpgc.chess.backend;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import software.ulpgc.chess.backend.infrastructure.BackendFactory;
import software.ulpgc.chess.backend.infrastructure.adapters.persistence.FileRoomRepository;
import software.ulpgc.chess.backend.architecture.model.MoveOrder;
import software.ulpgc.chess.backend.architecture.model.Room;
import software.ulpgc.chess.backend.architecture.model.Seat;
import software.ulpgc.chess.backend.architecture.model.TurnClaim;
import software.ulpgc.chess.backend.architecture.ports.ChessUseCases;
import software.ulpgc.chess.backend.architecture.ports.RepositoryException;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class FileRoomRepositoryTest {
    @TempDir Path directory;

    @Test
    void restartingPreservesBoardHistoryAndAuthenticationWithoutPlainTokens() throws IOException {
        ChessUseCases original = BackendFactory.service(new FileRoomRepository(directory));
        Seat white = original.create("María");
        Seat black = original.join(white.room().id(), "Iván");
        Room moved = original.move(new TurnClaim(white.room().id(), white.token(), 1), new MoveOrder("e2", "e4", null));
        Path file = directory.resolve(moved.id() + ".room");
        String persisted = Files.readString(file, StandardCharsets.UTF_8);
        assertFalse(persisted.contains(white.token()));
        assertFalse(persisted.contains(black.token()));
        assertTrue(persisted.contains("whiteTokenHash"));
        assertTrue(persisted.contains("schema=2"));
        assertFalse(persisted.contains("room="), "la persistencia no reutiliza el formato del contrato HTTP");
        ChessUseCases restarted = BackendFactory.service(new FileRoomRepository(directory));
        assertEquals(moved, restarted.get(moved.id()));
        Room reply = restarted.move(new TurnClaim(moved.id(), black.token(), 2), new MoveOrder("e7", "e5", null));
        assertEquals(2, reply.moves().size());
        assertEquals("Iván", reply.moves().get(1).player().name());
        assertEquals(reply, BackendFactory.service(new FileRoomRepository(directory)).get(moved.id()));
        try (var files = Files.list(directory)) { assertEquals(1, files.count()); }
    }

    @Test
    void corruptFileStopsReloadInsteadOfSilentlyLosingGame() throws IOException {
        ChessUseCases service = BackendFactory.service(new FileRoomRepository(directory));
        Seat created = service.create("Ana");
        Path file = directory.resolve(created.room().id() + ".room");
        Files.writeString(file, "schema=2\nid=" + created.room().id() + "\n", StandardCharsets.UTF_8);
        assertThrows(RepositoryException.class, () -> BackendFactory.service(new FileRoomRepository(directory)));
        assertTrue(Files.exists(file));
    }

    @Test
    void filenameTamperingIsDetected() throws IOException {
        ChessUseCases service = BackendFactory.service(new FileRoomRepository(directory));
        Seat created = service.create("Ana");
        Files.move(directory.resolve(created.room().id() + ".room"), directory.resolve("other.room"));
        assertThrows(RepositoryException.class, () -> BackendFactory.service(new FileRoomRepository(directory)));
    }

    @Test
    void leftoverTemporaryFileDoesNotReplaceCommittedGame() throws IOException {
        ChessUseCases service = BackendFactory.service(new FileRoomRepository(directory));
        Seat created = service.create("Ana");
        Files.writeString(directory.resolve(".room-interrupted.tmp"), "partial", StandardCharsets.UTF_8);
        assertEquals(created.room(), BackendFactory.service(new FileRoomRepository(directory)).get(created.room().id()));
    }

    @Test
    void fileInPlaceOfDirectoryFailsExplicitly() throws IOException {
        Path file = directory.resolve("not-a-directory");
        Files.writeString(file, "data");
        assertThrows(RepositoryException.class, () -> new FileRoomRepository(file));
    }
}
