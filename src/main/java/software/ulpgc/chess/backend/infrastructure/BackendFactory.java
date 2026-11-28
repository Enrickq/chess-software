package software.ulpgc.chess.backend.infrastructure;

import software.ulpgc.chess.backend.architecture.ports.ChessUseCases;
import software.ulpgc.chess.backend.architecture.ports.RoomRepository;
import software.ulpgc.chess.backend.architecture.usecases.ChessRooms;
import software.ulpgc.chess.core.domain.MoveRules;

import java.time.Clock;

public final class BackendFactory {
    private BackendFactory() { }

    public static ChessUseCases service(RoomRepository repository) {
        return service(repository, Clock.systemUTC());
    }

    public static ChessUseCases service(RoomRepository repository, Clock clock) {
        return new ChessRooms(repository, new MoveRules(), clock);
    }
}
