package software.ulpgc.chess.core.domain;

import software.ulpgc.chess.core.model.*;
import java.util.HashMap;
import java.util.Map;

public final class MoveRules {
    private enum Intent { MOVE, ATTACK }

    private record Step(Square from, Square to) {
        int dx() { return to.fileIndex() - from.fileIndex(); }
        int dy() { return to.rankIndex() - from.rankIndex(); }
    }

    public Position move(Position position, Square from, Square to, Piece promotion) {
        Step step = new Step(from, to);
        Piece piece = position.board().pieceAt(from);
        Piece target = position.board().pieceAt(to);
        validate(position, step, piece);
        Board next = boardAfter(position.board(), step, promoted(piece, to, promotion));
        if (isInCheck(next, piece.color())) throw new IllegalArgumentException("El movimiento deja tu rey en jaque");
        return new Position(next, stateAfter(position.state(), step, piece, target));
    }

    public boolean isInCheck(Board board, Color color) {
        Square king = board.pieces().entrySet().stream()
                .filter(e -> e.getValue().isKing() && e.getValue().color() == color)
                .map(Map.Entry::getKey).findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Falta el rey del jugador"));
        return board.pieces().entrySet().stream()
                .filter(e -> e.getValue().color() != color)
                .anyMatch(e -> validGeometry(board, e.getValue(), new Step(e.getKey(), king), Intent.ATTACK));
    }

    public GameOutcome outcome(Position position) {
        if (hasLegalMove(position)) return GameOutcome.ONGOING;
        return isInCheck(position.board(), position.state().turn()) ? GameOutcome.CHECKMATE : GameOutcome.STALEMATE;
    }

    private boolean hasLegalMove(Position position) {
        Color turn = position.state().turn();
        return position.board().pieces().entrySet().stream()
                .filter(entry -> entry.getValue().color() == turn)
                .anyMatch(entry -> canMoveFrom(position, entry.getKey()));
    }

    private boolean canMoveFrom(Position position, Square from) {
        for (int file = 1; file <= 8; file++)
            for (int rank = 1; rank <= 8; rank++)
                if (isLegal(position, from, Square.of(file, rank))) return true;
        return false;
    }

    private boolean isLegal(Position position, Square from, Square to) {
        try {
            move(position, from, to, null);
            return true;
        } catch (IllegalArgumentException illegal) {
            return false;
        }
    }

    private void validate(Position position, Step step, Piece piece) {
        Piece target = position.board().pieceAt(step.to());
        if (piece == null) throw new IllegalArgumentException("No hay pieza en el origen");
        if (piece.color() != position.state().turn()) throw new IllegalArgumentException("No es el turno de esa pieza");
        if (step.from().equals(step.to())) throw new IllegalArgumentException("El destino debe ser distinto del origen");
        if (target != null && target.color() == piece.color()) throw new IllegalArgumentException("No puedes capturar tu propia pieza");
        if (target != null && target.isKing()) throw new IllegalArgumentException("El rey no se captura");
        if (!validGeometry(position.board(), piece, step, Intent.MOVE))
            throw new IllegalArgumentException("Movimiento invalido (enroque y captura al paso no disponibles)");
    }

    private Piece promoted(Piece piece, Square to, Piece promotion) {
        boolean promotes = piece.isPawn() && (to.rankIndex() == 1 || to.rankIndex() == 8);
        if (promotion != null && !promotes) throw new IllegalArgumentException("Solo se promociona en la ultima fila");
        return promotes ? promotion(piece, promotion) : piece;
    }

    private static Board boardAfter(Board board, Step step, Piece result) {
        Map<Square, Piece> pieces = new HashMap<>(board.pieces());
        pieces.remove(step.from());
        pieces.put(step.to(), result);
        return new Board(pieces);
    }

    private State stateAfter(State old, Step step, Piece piece, Piece target) {
        Square enPassant = piece.isPawn() && Math.abs(step.dy()) == 2
                ? Square.of(step.from().fileIndex(), (step.from().rankIndex() + step.to().rankIndex()) / 2) : null;
        return new State(old.turn().opposite(), castlingAfter(old.castling(), step, piece), enPassant,
                piece.isPawn() || target != null ? 0 : Math.addExact(old.halfmove(), 1),
                old.turn() == Color.Black ? Math.addExact(old.fullmove(), 1) : old.fullmove());
    }

    private boolean validGeometry(Board board, Piece piece, Step step, Intent intent) {
        int ax = Math.abs(step.dx()), ay = Math.abs(step.dy());
        if (ax == 0 && ay == 0) return false;
        if (piece.isKnight()) return ax * ay == 2;
        if (piece.isKing()) return Math.max(ax, ay) == 1;
        if (piece.isPawn()) return pawnGeometry(board, piece, step, intent);
        boolean diagonal = ax == ay, straight = ax == 0 || ay == 0;
        boolean shape = piece.isBishop() ? diagonal : piece.isRook() ? straight : diagonal || straight;
        return shape && clearPath(board, step);
    }

    private boolean pawnGeometry(Board board, Piece piece, Step step, Intent intent) {
        int dx = step.dx(), dy = step.dy();
        int direction = piece.isWhite() ? 1 : -1;
        if (intent == Intent.ATTACK) return Math.abs(dx) == 1 && dy == direction;
        if (Math.abs(dx) == 1 && dy == direction) return board.pieceAt(step.to()) != null;
        if (dx != 0 || board.pieceAt(step.to()) != null) return false;
        if (dy == direction) return true;
        Square from = step.from();
        return dy == 2 * direction && from.rankIndex() == (piece.isWhite() ? 2 : 7)
                && board.pieceAt(Square.of(from.fileIndex(), from.rankIndex() + direction)) == null;
    }

    private boolean clearPath(Board board, Step step) {
        int dx = Integer.signum(step.dx()), dy = Integer.signum(step.dy());
        int x = step.from().fileIndex() + dx, y = step.from().rankIndex() + dy;
        while (x != step.to().fileIndex() || y != step.to().rankIndex()) {
            if (board.pieceAt(Square.of(x, y)) != null) return false;
            x += dx; y += dy;
        }
        return true;
    }

    private Piece promotion(Piece pawn, Piece selected) {
        if (selected == null) return pawn.isWhite() ? Piece.WhiteQueen : Piece.BlackQueen;
        if (selected.color() != pawn.color() || selected.isKing() || selected.isPawn())
            throw new IllegalArgumentException("Promocion debe ser dama, torre, alfil o caballo del mismo color");
        return selected;
    }

    private String castlingAfter(String rights, Step step, Piece piece) {
        String result = rights.equals("-") ? "" : rights;
        if (piece.isKing()) result = piece.isWhite() ? result.replace("K", "").replace("Q", "") : result.replace("k", "").replace("q", "");
        for (Square square : new Square[]{step.from(), step.to()}) result = switch (square.toString()) {
            case "a1" -> result.replace("Q", ""); case "h1" -> result.replace("K", "");
            case "a8" -> result.replace("q", ""); case "h8" -> result.replace("k", ""); default -> result;
        };
        return result.isEmpty() ? "-" : result;
    }
}
