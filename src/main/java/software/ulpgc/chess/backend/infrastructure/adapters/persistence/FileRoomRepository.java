package software.ulpgc.chess.backend.infrastructure.adapters.persistence;

import software.ulpgc.chess.backend.architecture.model.Credentials;
import software.ulpgc.chess.backend.architecture.model.Room;
import software.ulpgc.chess.backend.architecture.ports.RepositoryException;
import software.ulpgc.chess.backend.architecture.ports.RoomRepository;
import software.ulpgc.chess.backend.infrastructure.adapters.RoomViewMapper;
import software.ulpgc.chess.contract.WireCodec;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Map;

public final class FileRoomRepository implements RoomRepository {
    private static final String EXTENSION = ".room";
    private final Path directory;
    private final RoomViewMapper mapper = new RoomViewMapper();

    public FileRoomRepository(Path directory) {
        this.directory = directory.toAbsolutePath().normalize();
        try {
            Files.createDirectories(this.directory);
        } catch (IOException exception) {
            throw new RepositoryException("No se pudo preparar el directorio de partidas", exception);
        }
    }

    @Override
    public synchronized List<Room> findAll() {
        try (var files = Files.list(directory)) {
            return files.filter(path -> path.getFileName().toString().endsWith(EXTENSION)).sorted().map(this::read).toList();
        } catch (IOException | RuntimeException exception) {
            throw new RepositoryException("No se pudieron leer las partidas; revisa los archivos sin borrarlos", exception);
        }
    }

    @Override
    public synchronized void save(Room room) {
        Path temporary = null;
        try {
            temporary = Files.createTempFile(directory, ".room-", ".tmp");
            Files.writeString(temporary, serialize(room), StandardCharsets.UTF_8);
            Files.move(temporary, fileOf(room.id()), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException exception) {
            throw new RepositoryException("No se pudo guardar la partida; el cambio no se ha publicado", exception);
        } finally {
            deleteQuietly(temporary);
        }
    }

    private Room read(Path file) {
        try {
            Map<String, String> fields = WireCodec.decodeFields(Files.readString(file, StandardCharsets.UTF_8));
            if (!"1".equals(fields.get("schema"))) throw new IllegalArgumentException("Versión de persistencia desconocida");
            Room room = mapper.room(WireCodec.decodeRoom(required(fields, "room")),
                    new Credentials(required(fields, "whiteTokenHash"), required(fields, "blackTokenHash")));
            if (!file.equals(fileOf(room.id()))) throw new IllegalArgumentException("El archivo y la sala no coinciden");
            return room;
        } catch (IOException exception) {
            throw new RepositoryException("No se pudo leer " + file.getFileName(), exception);
        }
    }

    private String serialize(Room room) {
        return WireCodec.encodeFields(Map.of("schema", "1", "room", WireCodec.encodeRoom(mapper.view(room)),
                "whiteTokenHash", room.credentials().white(), "blackTokenHash", room.credentials().black()));
    }

    private Path fileOf(String roomId) {
        return directory.resolve(roomId + EXTENSION);
    }

    private String required(Map<String, String> fields, String key) {
        String value = fields.get(key);
        if (value == null) throw new IllegalArgumentException("Campo persistido ausente: " + key);
        return value;
    }

    private void deleteQuietly(Path temporary) {
        if (temporary == null) return;
        try { Files.deleteIfExists(temporary); }
        catch (IOException ignored) { }
    }
}
