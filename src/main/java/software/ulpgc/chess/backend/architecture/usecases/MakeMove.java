package software.ulpgc.chess.backend.architecture.usecases;

import software.ulpgc.chess.backend.architecture.model.Move;
import software.ulpgc.chess.backend.architecture.model.Room;
import software.ulpgc.chess.backend.architecture.ports.ChessException;
import software.ulpgc.chess.core.domain.MoveRules;
import software.ulpgc.chess.core.model.Color;
import software.ulpgc.chess.core.model.Piece;
import software.ulpgc.chess.core.model.Square;

import java.time.Clock;
import java.util.Locale;
import java.util.Optional;

import static software.ulpgc.chess.backend.architecture.ports.ChessException.Kind.CONFLICT;
import static software.ulpgc.chess.backend.architecture.ports.ChessException.Kind.INVALID;

public final class MakeMove {
    private final RoomRegistry registry;
    private final GameAccess access;
    private final PresenceTracker presence;
    private final MoveRules rules;
    private final Clock clock;

    public MakeMove(RoomRegistry registry, GameAccess access, PresenceTracker presence, MoveRules rules, Clock clock) {
        this.registry = registry;
        this.access = access;
        this.presence = presence;
        this.rules = rules;
        this.clock = clock;
    }

    public Room execute(String roomId, String token, long version, String from, String to, String promotion) {
        Room room = registry.find(roomId);
        Color color = access.playerOf(room, token, version);
        if (room.turn() != color) throw new ChessException(CONFLICT, "No es tu turno");
        Room played = registry.save(room.play(move(room, color, from, to, promotion)));
        presence.seen(roomId, color);
        return played;
    }

    private Move move(Room room, Color color, String from, String to, String promotion) {
        try {
            Square origin = Square.of(from);
            Square destination = Square.of(to);
            Optional<Piece> promoted = promotion(promotion, color);
            var position = rules.move(room.position(), origin, destination, promoted.orElse(null));
            return new Move(room.moves().size() + 1, origin, destination, promoted,
                    room.player(color), position, clock.instant());
        } catch (IllegalArgumentException exception) {
            throw new ChessException(INVALID, Optional.ofNullable(exception.getMessage()).orElse("Movimiento no válido"));
        }
    }

    private Optional<Piece> promotion(String value, Color color) {
        String symbol = value == null ? "" : value.strip().toLowerCase(Locale.ROOT);
        if (symbol.isEmpty()) return Optional.empty();
        if (!symbol.matches("[qrbn]")) throw new IllegalArgumentException("Promoción no válida");
        return Optional.of(Piece.fromSymbol(color == Color.White ? Character.toUpperCase(symbol.charAt(0)) : symbol.charAt(0)));
    }
}
