package software.ulpgc.chess.frontend.architecture.usecases;

import software.ulpgc.chess.contract.PresenceView.OpponentPresence;
import software.ulpgc.chess.contract.RoomView;
import software.ulpgc.chess.contract.SessionView;
import software.ulpgc.chess.frontend.architecture.ports.ChessBackend;
import software.ulpgc.chess.frontend.architecture.ports.MoveOrder;
import software.ulpgc.chess.frontend.architecture.ports.SessionStore;
import software.ulpgc.chess.frontend.architecture.ports.SessionStore.PlayerSession;
import software.ulpgc.chess.frontend.architecture.ports.Turn;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;

public final class ChessController {
    public static final String INITIAL_FEN = "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1";
    private final ChessBackend service;
    private final SessionStore sessionStore;
    private final Map<String, PlayerSession> sessions = new HashMap<>();
    private final List<Observer> observers = new CopyOnWriteArrayList<>();
    private PlayerSession remembered;
    private List<RoomView> rooms = List.of();
    private RoomView current;
    private OpponentPresence opponentPresence = OpponentPresence.UNKNOWN;
    private int replayIndex = -1;

    public ChessController(ChessBackend service) { this(service, SessionStore.TRANSIENT); }

    public ChessController(ChessBackend service, SessionStore sessionStore) {
        this.service = service;
        this.sessionStore = sessionStore;
        remembered = sessionStore.load().orElse(null);
    }

    public ChessController add(Observer observer) {
        observers.add(observer);
        return this;
    }

    public void remove(Observer observer) {
        observers.remove(observer);
    }

    private void notifyObservers() {
        View view = view();
        observers.forEach(o -> o.changed(view));
    }

    public CompletableFuture<Void> listRooms() {
        return service.rooms().thenAccept(loaded -> {
            rooms = List.copyOf(loaded);
            notifyObservers();
        });
    }
    public List<RoomView> rooms() { return rooms; }

    public CompletableFuture<Void> create(String player) {
        return service.create(requireText(player, "Escribe tu nombre.")).thenAcceptAsync(this::accept);
    }

    public CompletableFuture<Void> join(String id, String player) {
        String roomId = requireText(id, "Selecciona una sala o pega su código.");
        if (sessions.containsKey(roomId)) return watch(roomId);
        if (remembered != null && remembered.roomId().equals(roomId)) return resume();
        return service.join(roomId, requireText(player, "Escribe tu nombre.")).thenAcceptAsync(this::accept);
    }

    public boolean canResume() { return remembered != null; }

    public CompletableFuture<Void> resume() {
        PlayerSession session = remembered;
        if (session == null) throw new IllegalStateException("Aún no tienes una partida guardada.");
        return service.presence(session.roomId(), session.token()).thenAccept(loaded -> {
            sessions.put(session.roomId(), session);
            open(loaded.room(), loaded.opponentPresence());
        });
    }

    public CompletableFuture<Void> watch(String id) {
        return service.room(requireText(id, "Selecciona una sala o pega su código."))
                .thenAccept(loaded -> open(loaded, OpponentPresence.UNKNOWN));
    }

    public CompletableFuture<Void> refresh() {
        if (current == null) return listRooms();
        PlayerSession session = sessions.get(current.id());
        if (session == null || !(current.status().equals("ACTIVE") || current.status().equals("WAITING")))
            return service.room(current.id()).thenAccept(this::updateRoom);

        return service.presence(current.id(), session.token()).thenAccept(loaded -> {
            opponentPresence = loaded.opponentPresence();
            updateRoom(loaded.room());
        }).whenComplete((ignored, failure) -> {
            if (failure != null) opponentPresence = OpponentPresence.UNKNOWN;
        });
    }

    private void updateRoom(RoomView loaded) {
        current = loaded;
        if (replayIndex > loaded.moves().size()) replayIndex = loaded.moves().size();
        notifyObservers();
    }

    public CompletableFuture<Void> move(String from, String to, String promotion) {
        PlayerSession session = requireActiveSession();
        if (!view().canPlay()) throw new IllegalStateException("No puedes mover con el turno actual. Espera tu turno o actualiza la sala.");
        return service.move(turnOf(session), new MoveOrder(from, to, promotion)).thenAccept(this::updateRoom);
    }

    public CompletableFuture<Void> resign() {
        PlayerSession session = requireActiveSession();
        return service.resign(turnOf(session)).thenAccept(this::updateRoom);
    }

    private Turn turnOf(PlayerSession session) { return new Turn(current.id(), session.token(), current.version()); }

    public void replayAt(int index) {
        if (current == null || index < 0 || index > current.moves().size())
            throw new IllegalArgumentException("La posición solicitada no existe en el historial.");
        replayIndex = index;
    }

    public void live() { replayIndex = -1; }

    public View view() {
        if (current == null) return new View(null, "", true, 0, INITIAL_FEN, OpponentPresence.UNKNOWN);
        PlayerSession session = sessions.get(current.id());
        boolean live = replayIndex == -1;
        int index = live ? current.moves().size() : replayIndex;
        String fen = live ? current.fen() : index == 0 ? INITIAL_FEN : current.moves().get(index - 1).fen();
        return new View(current, session == null ? "" : session.color(), live, index, fen, opponentPresence);
    }

    private PlayerSession requireActiveSession() {
        if (current == null) throw new IllegalStateException("Primero entra en una sala.");
        PlayerSession session = sessions.get(current.id());
        if (session == null) throw new IllegalStateException("Estás viendo la partida como espectador.");
        if (replayIndex != -1) throw new IllegalStateException("Pulsa «En directo» antes de jugar.");
        if (!current.status().equals("ACTIVE")) throw new IllegalStateException("La partida no está en juego.");
        return session;
    }

    private void accept(SessionView session) {
        remembered = new PlayerSession(session.room().id(), session.token(), session.color());
        sessions.put(remembered.roomId(), remembered);
        open(session.room(), OpponentPresence.UNKNOWN);
        sessionStore.save(remembered);
    }

    private void open(RoomView room, OpponentPresence presence) {
        current = room;
        opponentPresence = presence;
        replayIndex = -1;
        notifyObservers();
    }

    private String requireText(String value, String message) {
        if (value == null || value.isBlank()) throw new IllegalArgumentException(message);
        return value.strip();
    }

    public interface Observer {
        void changed(View view);
    }

    public record View(RoomView room, String color, boolean live, int index, String fen,
                       OpponentPresence opponentPresence) {
        public boolean participant() { return !color.isEmpty(); }
        public boolean canResign() { return participant() && live && room != null && room.status().equals("ACTIVE"); }
        public boolean canPlay() {
            if (!canResign() || fen == null) return false;
            String[] fields = fen.strip().split("\\s+");
            if (fields.length < 2) return false;
            return color.equals("White") && fields[1].equals("w")
                    || color.equals("Black") && fields[1].equals("b");
        }
    }
}
