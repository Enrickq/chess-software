package software.ulpgc.chess.backend.architecture.usecases;

import software.ulpgc.chess.backend.architecture.model.Room;
import software.ulpgc.chess.backend.architecture.ports.ChessException;
import software.ulpgc.chess.core.model.Color;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;

import static software.ulpgc.chess.backend.architecture.ports.ChessException.Kind.FORBIDDEN;

public final class PlayerCredentials {
    private final SecureRandom random = new SecureRandom();

    public String issue() {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    public String hash(String token) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException impossible) {
            throw new IllegalStateException("La plataforma Java no proporciona SHA-256", impossible);
        }
    }

    public Color authenticate(Room room, String token) {
        if (token == null || token.isBlank() || token.length() > 256) throw forbidden();
        String supplied = hash(token);
        if (same(supplied, room.credentials().white())) return Color.White;
        if (!room.credentials().black().isEmpty() && same(supplied, room.credentials().black())) return Color.Black;
        throw forbidden();
    }

    private boolean same(String first, String second) {
        return MessageDigest.isEqual(first.getBytes(StandardCharsets.US_ASCII), second.getBytes(StandardCharsets.US_ASCII));
    }

    private ChessException forbidden() {
        return new ChessException(FORBIDDEN, "Credencial de jugador no válida");
    }
}
