package software.ulpgc.chess.verification;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import software.ulpgc.chess.core.adapters.FenPositionDeserializer;
import software.ulpgc.chess.core.adapters.FenPositionSerializer;
import software.ulpgc.chess.backend.infrastructure.BackendFactory;
import software.ulpgc.chess.backend.infrastructure.adapters.persistence.FileRoomRepository;
import software.ulpgc.chess.backend.infrastructure.adapters.http.HttpChessServer;
import software.ulpgc.chess.backend.architecture.usecases.ChessService;
import software.ulpgc.chess.core.domain.MoveRules;
import software.ulpgc.chess.frontend.infrastructure.adapters.http.HttpChessService;
import software.ulpgc.chess.frontend.infrastructure.adapters.local.FileSessionStore;
import software.ulpgc.chess.frontend.infrastructure.adapters.swing.ChessPanel;
import software.ulpgc.chess.frontend.architecture.usecases.ChessController;
import software.ulpgc.chess.frontend.architecture.ports.ServiceException;
import software.ulpgc.chess.frontend.architecture.ports.SessionStore.PlayerSession;

import javax.imageio.ImageIO;
import javax.swing.JLabel;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Container;
import java.awt.image.BufferedImage;
import java.net.URI;
import java.net.http.HttpClient;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import static org.junit.jupiter.api.Assertions.*;
import static software.ulpgc.chess.contract.PresenceView.OpponentPresence.*;

/** Real HTTP, real disk adapter and the same controllers/panel used by the desktop frontend. */
class EndToEndTest {
    @TempDir Path data;

    @Test void reopeningTheClientRecoversItsSeatAndContinuesTheSameGame() throws Exception {
        try (var server = server(); var http = HttpClient.newHttpClient()) {
            URI endpoint = URI.create("http://127.0.0.1:" + server.port());
            var service = new HttpChessService(endpoint, http);
            Path profile = data.resolve("profiles/luis.chess-session");
            var white = new ChessController(service);
            var black = new ChessController(service, new FileSessionStore(profile, endpoint));
            assertFalse(black.canResume());
            await(white.create("Ana"));
            String room = white.view().room().id();
            await(black.join(room, "Luis"));
            await(white.refresh());
            await(white.move("e2", "e4", ""));
            var before = white.view().room();

            var reopened = new ChessController(service, new FileSessionStore(profile, endpoint));
            assertTrue(reopened.canResume());
            assertNull(reopened.view().room());
            await(reopened.resume());
            assertEquals(before, reopened.view().room());
            assertEquals("Black", reopened.view().color());
            assertTrue(reopened.view().canPlay());
            await(reopened.move("e7", "e5", ""));
            assertEquals(2, reopened.view().room().moves().size());
            assertEquals(before.version() + 1, reopened.view().room().version());

            URI otherServer = URI.create(endpoint + "/other");
            assertThrows(IllegalStateException.class, () -> new FileSessionStore(profile, otherServer).load());
            var invalidProfile = new FileSessionStore(data.resolve("invalid.chess-session"), endpoint);
            invalidProfile.save(new PlayerSession(room, "0".repeat(43), "Black"));
            var stranger = new ChessController(service, invalidProfile);
            assertThrows(ServiceException.class, () -> await(stranger.resume()));
            assertFalse(stranger.view().participant());
        }
    }

    @Test void rivalTimesOutAndReturnsWithoutChangingTheGame() throws Exception {
        var time = new TestClock(new AtomicReference<>(Instant.parse("2026-01-01T00:00:00Z")), ZoneOffset.UTC);
        var service = new ChessService(new FileRoomRepository(data),
                new FenPositionSerializer(), new FenPositionDeserializer(), new MoveRules(), time);
        try (var server = new HttpChessServer("127.0.0.1", 0, service);
             var http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build()) {
            server.start();
            ChessController white = client(server, http), black = client(server, http), spectator = client(server, http);
            await(white.create("Ana"));
            var id = white.view().room().id();
            await(black.join(id, "Luis"));
            await(white.refresh());
            assertEquals(CONNECTED, white.view().opponentPresence());
            await(white.move("e2", "e4", ""));
            var before = white.view().room();
            var saved = Files.readString(data.resolve(id + ".room"));
            var anonymous = new HttpChessService(URI.create("http://127.0.0.1:" + server.port()), http);
            var unauthorized = assertThrows(ExecutionException.class,
                    () -> anonymous.presence(id, "invalid").get(5, TimeUnit.SECONDS));
            assertInstanceOf(ServiceException.class, unauthorized.getCause());
            assertTrue(unauthorized.getCause().getMessage().contains("HTTP 403"));

            time.advanceSeconds(11);
            await(white.refresh());
            assertEquals(CONNECTED, white.view().opponentPresence());
            time.advanceSeconds(1);
            await(spectator.watch(id));
            await(spectator.refresh());
            assertEquals(UNKNOWN, spectator.view().opponentPresence());
            await(white.refresh());
            assertEquals(DISCONNECTED, white.view().opponentPresence());
            SwingUtilities.invokeAndWait(() -> assertTrue(hasLabel(new ChessPanel(white), "Rival desconectado")));
            assertEquals(before, white.view().room());
            assertEquals(saved, Files.readString(data.resolve(id + ".room")));

            await(black.refresh());
            await(white.refresh());
            assertEquals(CONNECTED, white.view().opponentPresence());
            SwingUtilities.invokeAndWait(() -> assertTrue(hasLabel(new ChessPanel(white), "Rival conectado")));
            await(black.move("e7", "e5", ""));
            assertEquals(2, black.view().room().moves().size());
        }
    }

    @Test void twoFrontendsReplayAndRecoverPersistedGame() throws Exception {
        try (HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build()) {
            String id;
            String finalFen;
            try (var server = server()) {
                ChessController white = client(server, http), black = client(server, http), spectator = client(server, http);
                await(white.create("Ana"));
                id = white.view().room().id();
                await(white.listRooms());
                capture(white, "01-sala.png", "Sala creada por Ana. Código listo para compartir con el segundo jugador.");
                await(black.join(id, "Luis"));
                await(white.refresh());
                assertEquals("ACTIVE", white.view().room().status());
                long versionBeforeInvalidMove = white.view().room().version();
                assertThrows(ServiceException.class, () -> await(white.move("e2", "e5", "")));
                await(white.refresh());
                assertEquals(versionBeforeInvalidMove, white.view().room().version());
                assertEquals(0, white.view().room().moves().size());
                await(white.move("e2", "e4", ""));
                await(black.refresh()); await(black.move("e7", "e5", ""));
                await(white.refresh()); await(white.move("g1", "f3", ""));
                await(black.refresh()); await(black.move("b8", "c6", ""));
                await(white.refresh()); await(white.listRooms());
                finalFen = white.view().room().fen();
                assertEquals(4, white.view().room().moves().size());
                capture(white, "02-tablero.png", "Dos jugadores conectados por HTTP. Cuatro movimientos registrados y guardados en disco.");
                await(spectator.watch(id)); await(spectator.listRooms()); spectator.replayAt(2);
                assertFalse(spectator.view().live());
                assertEquals(spectator.view().room().moves().get(1).fen(), spectator.view().fen());
                assertNotEquals(finalFen, spectator.view().fen());
                assertThrows(IllegalStateException.class, () -> spectator.move("a2", "a3", ""));
                capture(spectator, "03-historico.png", "Reproducción: posición tras e2–e4 y e7–e5. El historial conserva las cuatro jugadas.");
                spectator.live();
                assertEquals(finalFen, spectator.view().fen());
            }
            ChessController observer;
            try (var restarted = server()) {
                observer = client(restarted, http);
                await(observer.watch(id));
                assertEquals(finalFen, observer.view().room().fen());
                assertEquals(4, observer.view().room().moves().size());
                observer.replayAt(0);
                assertEquals(ChessController.INITIAL_FEN, observer.view().fen());
            }
            assertThrows(ServiceException.class, () -> await(observer.refresh()));
            assertEquals(4, observer.view().room().moves().size(), "La desconexión no borra la vista cargada");
        }
    }

    /** Only the JUnit thread waits; application code consumes asynchronous completions. */
    private void await(CompletableFuture<Void> operation) throws Exception {
        try { operation.get(10, TimeUnit.SECONDS); }
        catch (ExecutionException e) {
            if (e.getCause() instanceof RuntimeException cause) throw cause;
            if (e.getCause() instanceof Error cause) throw cause;
            throw e;
        }
    }

    private HttpChessServer server() throws Exception {
        var result = new HttpChessServer("127.0.0.1",0, BackendFactory.service(new FileRoomRepository(data)));
        result.start(); return result;
    }
    private ChessController client(HttpChessServer server, HttpClient http) {
        return new ChessController(new HttpChessService(URI.create("http://127.0.0.1:" + server.port()), http));
    }
    private void capture(ChessController controller, String name, String message) throws Exception {
        String output = System.getProperty("chess.evidence");
        if (output == null || output.isBlank()) return;
        Path directory = Path.of(output);
        Files.createDirectories(directory);
        BufferedImage image = new BufferedImage(1280, 820, BufferedImage.TYPE_INT_RGB);
        SwingUtilities.invokeAndWait(() -> {
            ChessPanel panel = new ChessPanel(controller);
            panel.loadView("HTTP local verificado", message);
            panel.setSize(image.getWidth(), image.getHeight());
            layout(panel);
            var graphics = image.createGraphics();
            try { panel.printAll(graphics); } finally { graphics.dispose(); }
            panel.stopPolling();
        });
        assertTrue(ImageIO.write(image, "png", directory.resolve(name).toFile()));
    }
    private static void layout(Container parent) {
        parent.doLayout();
        for (Component child : parent.getComponents()) if (child instanceof Container container) layout(container);
    }

    private static boolean hasLabel(Container parent, String text) {
        for (Component child : parent.getComponents()) {
            if (child instanceof JLabel label && text.equals(label.getText())) return true;
            if (child instanceof Container container && hasLabel(container, text)) return true;
        }
        return false;
    }

    private static final class TestClock extends Clock {
        private final AtomicReference<Instant> instant;
        private final ZoneId zone;

        private TestClock(AtomicReference<Instant> instant, ZoneId zone) {
            this.instant = instant;
            this.zone = zone;
        }

        void advanceSeconds(long seconds) { instant.updateAndGet(value -> value.plusSeconds(seconds)); }
        @Override public Instant instant() { return instant.get(); }
        @Override public ZoneId getZone() { return zone; }
        @Override public Clock withZone(ZoneId zone) { return new TestClock(instant, zone); }
    }
}
