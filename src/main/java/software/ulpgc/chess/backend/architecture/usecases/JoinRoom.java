package software.ulpgc.chess.backend.architecture.usecases;

import software.ulpgc.chess.backend.architecture.model.Player;
import software.ulpgc.chess.backend.architecture.model.Room;
import software.ulpgc.chess.backend.architecture.model.Seat;
import software.ulpgc.chess.backend.architecture.ports.ChessException;
import software.ulpgc.chess.core.model.Color;

import static software.ulpgc.chess.backend.architecture.ports.ChessException.Kind.CONFLICT;

public final class JoinRoom {
    private final RoomRegistry registry;
    private final PlayerCredentials credentials;
    private final PresenceTracker presence;

    public JoinRoom(RoomRegistry registry, PlayerCredentials credentials, PresenceTracker presence) {
        this.registry = registry;
        this.credentials = credentials;
        this.presence = presence;
    }

    public Seat execute(String roomId, String playerName) {
        Player black = PlayerNames.validated(playerName);
        Room room = registry.find(roomId);
        if (!room.status().isWaiting()) throw new ChessException(CONFLICT, "La sala ya tiene dos jugadores");
        if (room.white().sameNameAs(black)) throw new ChessException(CONFLICT, "Usa un nombre distinto al del otro jugador");
        String token = credentials.issue();
        Room joined = registry.save(room.seat(black, credentials.hash(token)));
        presence.seen(roomId, Color.Black);
        return new Seat(joined, token, Color.Black);
    }
}
