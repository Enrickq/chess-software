package software.ulpgc.chess.backend.architecture.ports;

import software.ulpgc.chess.backend.architecture.model.Room;

import java.util.List;

public interface RoomRepository {
    List<Room> findAll();
    void save(Room room);
}
