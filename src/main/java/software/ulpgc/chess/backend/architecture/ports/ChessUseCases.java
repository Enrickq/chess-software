package software.ulpgc.chess.backend.architecture.ports;

import software.ulpgc.chess.backend.architecture.model.MoveOrder;
import software.ulpgc.chess.backend.architecture.model.Room;
import software.ulpgc.chess.backend.architecture.model.RoomPresence;
import software.ulpgc.chess.backend.architecture.model.Seat;
import software.ulpgc.chess.backend.architecture.model.TurnClaim;

import java.util.List;

public interface ChessUseCases {
    List<Room> list();
    Room get(String id);
    RoomPresence presence(String id, String token);
    Seat create(String player);
    Seat join(String id, String player);
    Room move(TurnClaim claim, MoveOrder order);
    Room resign(TurnClaim claim);
}
