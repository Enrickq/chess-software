package software.ulpgc.chess.backend.architecture.model;

import software.ulpgc.chess.core.model.Color;
import software.ulpgc.chess.core.model.Position;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

public record Room(String id, Player white, Player black, RoomStatus status, Position position,
                   long version, Instant createdAt, List<Move> moves, Credentials credentials) {

    public Room {
        moves = List.copyOf(moves);
    }

    public static Room open(String id, Player white, String whiteCredential, Instant createdAt) {
        return new Room(id, white, Player.NOBODY, RoomStatus.WAITING, Position.initial(), 0,
                createdAt, List.of(), Credentials.of(whiteCredential));
    }

    public Room seat(Player black, String blackCredential) {
        return next(black, RoomStatus.ACTIVE, position, moves, credentials.withBlack(blackCredential));
    }

    public Room play(Move move) {
        return play(move, status);
    }

    public Room play(Move move, RoomStatus after) {
        return next(black, after, move.position(), with(move), credentials);
    }

    public Room resignedBy(Color color) {
        return next(black, RoomStatus.wonBy(color.opposite()), position, moves, credentials);
    }

    public Color turn() {
        return position.state().turn();
    }

    public Player player(Color color) {
        return color == Color.White ? white : black;
    }

    private List<Move> with(Move move) {
        List<Move> result = new ArrayList<>(moves);
        result.add(move);
        return result;
    }

    private Room next(Player black, RoomStatus status, Position position, List<Move> moves, Credentials credentials) {
        return new Room(id, white, black, status, position, Math.addExact(version, 1), createdAt, moves, credentials);
    }
}
