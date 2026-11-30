package software.ulpgc.chess.core.model;

import java.util.HashMap;
import java.util.Map;

public record Board(Map<Square, Piece> pieces) {

    public Board { pieces = Map.copyOf(pieces); }

    public Piece pieceAt(Square square) { return pieces.get(square); }

    public Piece pieceAt(String square) { return pieceAt(Square.of(square)); }

    public static Board initial() {
        return new Board(initialPieces());
    }

    public Board move(Square from, Square to) {
        if (from.equals(to)) throw new IllegalArgumentException("Origen y destino son iguales");
        if (!pieces.containsKey(from)) throw new IllegalArgumentException("No hay pieza en el origen");
        Map<Square, Piece> newPieces = new HashMap<>(this.pieces);
        Piece movingPiece = newPieces.remove(from);
        newPieces.put(to, movingPiece);
        return new Board(Map.copyOf(newPieces));
    }

    private static Map<Square, Piece> initialPieces() {
        Piece[] white = {Piece.WhiteRook, Piece.WhiteKnight, Piece.WhiteBishop, Piece.WhiteQueen,
                Piece.WhiteKing, Piece.WhiteBishop, Piece.WhiteKnight, Piece.WhiteRook};
        Piece[] black = {Piece.BlackRook, Piece.BlackKnight, Piece.BlackBishop, Piece.BlackQueen,
                Piece.BlackKing, Piece.BlackBishop, Piece.BlackKnight, Piece.BlackRook};
        Map<Square, Piece> pieces = new HashMap<>();
        for (int file = 1; file <= 8; file++) {
            pieces.put(Square.of(file, 1), white[file - 1]);
            pieces.put(Square.of(file, 2), Piece.WhitePawn);
            pieces.put(Square.of(file, 7), Piece.BlackPawn);
            pieces.put(Square.of(file, 8), black[file - 1]);
        }
        return pieces;
    }
}
