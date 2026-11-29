package software.ulpgc.chess.backend.architecture.usecases;

import software.ulpgc.chess.backend.architecture.model.Room;
import software.ulpgc.chess.backend.architecture.model.TurnClaim;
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

    public Room execute(TurnClaim claim) {
        Room room = registry.find(claim.roomId());
        Color color = access.playerOf(room, claim.token(), claim.version());
        Room resigned = registry.save(room.resignedBy(color));
        presence.forget(claim.roomId());
        return resigned;
    }
}
