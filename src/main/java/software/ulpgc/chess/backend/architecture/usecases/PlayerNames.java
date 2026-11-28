package software.ulpgc.chess.backend.architecture.usecases;

import software.ulpgc.chess.backend.architecture.model.Player;
import software.ulpgc.chess.backend.architecture.ports.ChessException;

import static software.ulpgc.chess.backend.architecture.ports.ChessException.Kind.INVALID;

final class PlayerNames {
    private static final int MAX_LENGTH = 40;

    private PlayerNames() { }

    static Player validated(String value) {
        if (value == null) throw new ChessException(INVALID, "El nombre es obligatorio");
        String name = value.strip();
        if (name.isEmpty() || name.length() > MAX_LENGTH || name.codePoints().anyMatch(Character::isISOControl))
            throw new ChessException(INVALID, "El nombre debe tener entre 1 y 40 caracteres sin controles");
        return new Player(name);
    }
}
