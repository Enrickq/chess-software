package software.ulpgc.chess.backend.infrastructure.adapters.http;

import software.ulpgc.chess.backend.architecture.model.*;
import software.ulpgc.chess.contract.MoveView;
import software.ulpgc.chess.contract.PresenceView;
import software.ulpgc.chess.contract.RoomView;
import software.ulpgc.chess.contract.SessionView;
import software.ulpgc.chess.core.adapters.FenPositionSerializer;
import software.ulpgc.chess.core.ports.PositionSerializer;

public final class RoomViewMapper {
    private final PositionSerializer serializer;

    public RoomViewMapper() {
        this(new FenPositionSerializer());
    }

    public RoomViewMapper(PositionSerializer serializer) {
        this.serializer = serializer;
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

    private MoveView view(Move move) {
        String promotion = move.promotion().map(piece -> String.valueOf(Character.toLowerCase(piece.symbol()))).orElse("");
        return new MoveView(move.number(), move.from().toString(), move.to().toString(), promotion,
                move.player().name(), serializer.serialize(move.position()), move.at().toString());
    }
}
