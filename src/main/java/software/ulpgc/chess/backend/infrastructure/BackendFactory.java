package software.ulpgc.chess.backend.infrastructure;

import software.ulpgc.chess.core.adapters.FenPositionDeserializer;
import software.ulpgc.chess.core.adapters.FenPositionSerializer;
import software.ulpgc.chess.backend.architecture.usecases.ChessService;
import software.ulpgc.chess.backend.architecture.ports.RoomRepository;

/** Assembles the chosen adapters without coupling the application to their classes. */
public final class BackendFactory {
    private BackendFactory() { }

    public static ChessService service(RoomRepository repository) {
        return new ChessService(repository, new FenPositionSerializer(), new FenPositionDeserializer());
    }
}
