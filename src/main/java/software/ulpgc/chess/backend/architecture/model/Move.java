package software.ulpgc.chess.backend.architecture.model;

import software.ulpgc.chess.core.model.Piece;
import software.ulpgc.chess.core.model.Position;
import software.ulpgc.chess.core.model.Square;

import java.time.Instant;
import java.util.Optional;

public record Move(int number, Square from, Square to, Optional<Piece> promotion,
                   Player player, Position position, Instant at) {
}
