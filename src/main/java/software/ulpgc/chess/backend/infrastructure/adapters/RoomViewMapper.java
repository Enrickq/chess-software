package software.ulpgc.chess.backend.infrastructure.adapters;

import software.ulpgc.chess.backend.architecture.model.*;
import software.ulpgc.chess.contract.MoveView;
import software.ulpgc.chess.contract.PresenceView;
import software.ulpgc.chess.contract.RoomView;
import software.ulpgc.chess.contract.SessionView;
import software.ulpgc.chess.core.adapters.FenPositionDeserializer;
import software.ulpgc.chess.core.adapters.FenPositionSerializer;
import software.ulpgc.chess.core.model.Piece;
import software.ulpgc.chess.core.model.Square;
import software.ulpgc.chess.core.ports.PositionDeserializer;
import software.ulpgc.chess.core.ports.PositionSerializer;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;

public final class RoomViewMapper {
    private final PositionSerializer serializer;
    private final PositionDeserializer deserializer;

    public RoomViewMapper() {
        this(new FenPositionSerializer(), new FenPositionDeserializer());
    }

    public RoomViewMapper(PositionSerializer serializer, PositionDeserializer deserializer) {
        this.serializer = serializer;
        this.deserializer = deserializer;
    }

    public RoomView view(Room room) {
        return new RoomView(room.id(), room.white().name(), room.black().name(), room.status().name(),
                serializer.serialize(room.position()), room.version(), room.createdAt().toString(),
                room.moves().stream().map(this::view).toList());
    }

    public SessionView view(Seat seat) {
        return new SessionView(view(seat.room()), seat.token(), seat.color().name());
    }

    public PresenceView view(RoomPresence presence) {
        return new PresenceView(view(presence.room()), PresenceView.OpponentPresence.valueOf(presence.opponent().name()));
    }

    public Room room(RoomView view, Credentials credentials) {
        Player white = new Player(view.white());
        Player black = new Player(view.black());
        List<Move> moves = IntStream.range(0, view.moves().size())
                .mapToObj(i -> move(view.moves().get(i), i % 2 == 0 ? white : black, i % 2 == 0))
                .toList();
        return new Room(view.id(), white, black, RoomStatus.valueOf(view.status()), deserializer.deserialize(view.fen()),
                view.version(), Instant.parse(view.createdAt()), moves, credentials);
    }

    private MoveView view(Move move) {
        String promotion = move.promotion().map(piece -> String.valueOf(Character.toLowerCase(piece.symbol()))).orElse("");
        return new MoveView(move.number(), move.from().toString(), move.to().toString(), promotion,
                move.player().name(), serializer.serialize(move.position()), move.at().toString());
    }

    private Move move(MoveView view, Player player, boolean white) {
        return new Move(view.number(), Square.of(view.from()), Square.of(view.to()), promotion(view.promotion(), white),
                player, deserializer.deserialize(view.fen()), Instant.parse(view.at()));
    }

    private Optional<Piece> promotion(String symbol, boolean white) {
        if (symbol.isEmpty()) return Optional.empty();
        char value = symbol.charAt(0);
        return Optional.of(Piece.fromSymbol(white ? Character.toUpperCase(value) : value));
    }
}
