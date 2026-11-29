package software.ulpgc.chess.backend.architecture.usecases;

import software.ulpgc.chess.backend.architecture.model.Room;
import software.ulpgc.chess.backend.architecture.model.Seat;
import software.ulpgc.chess.core.model.Color;

import java.time.Clock;
import java.util.UUID;

public final class CreateRoom {
    private final RoomRegistry registry;
    private final PlayerCredentials credentials;
    private final PresenceTracker presence;
    private final Clock clock;

    public CreateRoom(RoomRegistry registry, PlayerCredentials credentials, PresenceTracker presence, Clock clock) {
        this.registry = registry;
        this.credentials = credentials;
        this.presence = presence;
        this.clock = clock;
    }

    public Seat execute(String playerName) {
        var white = PlayerNames.validated(playerName);
        String token = credentials.issue();
        Room room = registry.save(Room.open(UUID.randomUUID().toString(), white, credentials.hash(token), clock.instant()));
        presence.seen(room.id(), Color.White);
        return new Seat(room, token, Color.White);
    }
}
