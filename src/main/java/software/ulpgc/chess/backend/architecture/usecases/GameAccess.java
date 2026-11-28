package software.ulpgc.chess.backend.architecture.usecases;

import software.ulpgc.chess.backend.architecture.model.Room;
import software.ulpgc.chess.backend.architecture.ports.ChessException;
import software.ulpgc.chess.core.model.Color;

import static software.ulpgc.chess.backend.architecture.ports.ChessException.Kind.CONFLICT;
import static software.ulpgc.chess.backend.architecture.ports.ChessException.Kind.INVALID;

public final class GameAccess {
    private final PlayerCredentials credentials;

    public GameAccess(PlayerCredentials credentials) {
        this.credentials = credentials;
    }

    public Color playerOf(Room room, String token, long version) {
        Color color = credentials.authenticate(room, token);
        if (version < 0) throw new ChessException(INVALID, "La versión debe ser un entero no negativo");
        if (room.version() != version)
            throw new ChessException(CONFLICT, "La partida ha cambiado: actualiza antes de continuar");
        if (!room.status().isActive()) throw new ChessException(CONFLICT, "La partida no está activa");
        return color;
    }
}
