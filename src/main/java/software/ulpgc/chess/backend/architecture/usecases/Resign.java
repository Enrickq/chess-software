package software.ulpgc.chess.backend.architecture.usecases;

import software.ulpgc.chess.backend.architecture.model.Room;
import software.ulpgc.chess.core.model.Color;

public final class Resign {
    private final RoomRegistry registry;
    private final GameAccess access;
    private final PresenceTracker presence;

    public Resign(RoomRegistry registry, GameAccess access, PresenceTracker presence) {
        this.registry = registry;
        this.access = access;
        this.presence = presence;
    }

    public Room execute(String roomId, String token, long version) {
        Room room = registry.find(roomId);
        Color color = access.playerOf(room, token, version);
        Room resigned = registry.save(room.resignedBy(color));
        presence.forget(roomId);
        return resigned;
    }
}
