package software.ulpgc.chess.frontend.architecture.ports;

import software.ulpgc.chess.contract.PresenceView;
import software.ulpgc.chess.contract.RoomView;
import software.ulpgc.chess.contract.SessionView;

import java.util.List;
import java.util.concurrent.CompletableFuture;

public interface ChessBackend {
    CompletableFuture<List<RoomView>> rooms();
    CompletableFuture<RoomView> room(String id);
    CompletableFuture<PresenceView> presence(String id, String token);
    CompletableFuture<SessionView> create(String player);
    CompletableFuture<SessionView> join(String id, String player);
    CompletableFuture<RoomView> move(Turn turn, MoveOrder order);
    CompletableFuture<RoomView> resign(Turn turn);
}
