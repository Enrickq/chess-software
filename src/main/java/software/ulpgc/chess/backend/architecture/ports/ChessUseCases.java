package software.ulpgc.chess.backend.architecture.ports;

import software.ulpgc.chess.backend.architecture.model.Room;
import software.ulpgc.chess.backend.architecture.model.RoomPresence;
import software.ulpgc.chess.backend.architecture.model.Seat;

import java.util.List;

public interface ChessUseCases {
    List<Room> list();
    Room get(String id);
    RoomPresence presence(String id, String token);
    Seat create(String player);
    Seat join(String id, String player);
    Room move(String id, String token, long version, String from, String to, String promotion);
    Room resign(String id, String token, long version);
}
