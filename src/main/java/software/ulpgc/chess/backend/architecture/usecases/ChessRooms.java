package software.ulpgc.chess.backend.architecture.usecases;

import software.ulpgc.chess.backend.architecture.model.Room;
import software.ulpgc.chess.backend.architecture.model.RoomPresence;
import software.ulpgc.chess.backend.architecture.model.Seat;
import software.ulpgc.chess.backend.architecture.ports.ChessUseCases;
import software.ulpgc.chess.backend.architecture.ports.RoomRepository;
import software.ulpgc.chess.core.domain.MoveRules;

import java.time.Clock;
import java.util.List;

public final class ChessRooms implements ChessUseCases {
    private final RoomRegistry registry;
    private final CreateRoom createRoom;
    private final JoinRoom joinRoom;
    private final MakeMove makeMove;
    private final Resign resign;
    private final CheckPresence checkPresence;

    public ChessRooms(RoomRepository repository, MoveRules rules, Clock clock) {
        var credentials = new PlayerCredentials();
        var access = new GameAccess(credentials);
        var presence = new PresenceTracker(clock);
        this.registry = new RoomRegistry(repository);
        this.createRoom = new CreateRoom(registry, credentials, presence, clock);
        this.joinRoom = new JoinRoom(registry, credentials, presence);
        this.makeMove = new MakeMove(registry, access, presence, rules, clock);
        this.resign = new Resign(registry, access, presence);
        this.checkPresence = new CheckPresence(registry, credentials, presence);
    }

    @Override public synchronized List<Room> list() { return registry.all(); }

    @Override public synchronized Room get(String id) { return registry.find(id); }

    @Override public synchronized RoomPresence presence(String id, String token) {
        return checkPresence.execute(id, token);
    }

    @Override public synchronized Seat create(String player) { return createRoom.execute(player); }

    @Override public synchronized Seat join(String id, String player) { return joinRoom.execute(id, player); }

    @Override public synchronized Room move(String id, String token, long version, String from, String to, String promotion) {
        return makeMove.execute(id, token, version, from, to, promotion);
    }

    @Override public synchronized Room resign(String id, String token, long version) {
        return resign.execute(id, token, version);
    }
}
