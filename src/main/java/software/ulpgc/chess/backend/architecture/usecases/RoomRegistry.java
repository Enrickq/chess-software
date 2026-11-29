package software.ulpgc.chess.backend.architecture.usecases;

import software.ulpgc.chess.backend.architecture.model.Room;
import software.ulpgc.chess.backend.architecture.ports.ChessException;
import software.ulpgc.chess.backend.architecture.ports.RoomRepository;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static software.ulpgc.chess.backend.architecture.ports.ChessException.Kind.NOT_FOUND;

public final class RoomRegistry {
    private final RoomRepository repository;
    private final Map<String, Room> rooms = new LinkedHashMap<>();

    public RoomRegistry(RoomRepository repository) {
        this.repository = repository;
        repository.findAll().forEach(room -> rooms.put(room.id(), room));
    }

    public Room find(String id) {
        Room room = rooms.get(id);
        if (room == null) throw new ChessException(NOT_FOUND, "La sala no existe");
        return room;
    }

    public List<Room> all() {
        return rooms.values().stream()
                .sorted(Comparator.comparing(Room::createdAt).thenComparing(Room::id))
                .toList();
    }

    public Room save(Room room) {
        repository.save(room);
        rooms.put(room.id(), room);
        return room;
    }
}
