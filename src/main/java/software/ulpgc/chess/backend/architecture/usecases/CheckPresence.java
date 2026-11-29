package software.ulpgc.chess.backend.architecture.usecases;

import software.ulpgc.chess.backend.architecture.model.Presence;
import software.ulpgc.chess.backend.architecture.model.Room;
import software.ulpgc.chess.backend.architecture.model.RoomPresence;
import software.ulpgc.chess.core.model.Color;

public final class CheckPresence {
    private final RoomRegistry registry;
    private final PlayerCredentials credentials;
    private final PresenceTracker presence;

    public CheckPresence(RoomRegistry registry, PlayerCredentials credentials, PresenceTracker presence) {
        this.registry = registry;
        this.credentials = credentials;
        this.presence = presence;
    }

    public RoomPresence execute(String roomId, String token) {
        Room room = registry.find(roomId);
        Color color = credentials.authenticate(room, token);
        if (room.status().isOpen()) presence.seen(roomId, color);
        Presence opponent = room.status().isActive() ? presence.of(roomId, color.opposite()) : Presence.UNKNOWN;
        return new RoomPresence(room, opponent);
    }
}
