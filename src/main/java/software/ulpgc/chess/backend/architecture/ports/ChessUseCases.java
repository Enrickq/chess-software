package software.ulpgc.chess.backend.architecture.ports;

import software.ulpgc.chess.contract.PresenceView;
import software.ulpgc.chess.contract.RoomView;
import software.ulpgc.chess.contract.SessionView;

import java.util.List;

/** Inbound application port used by transport adapters. */
public interface ChessUseCases {
    List<RoomView> list();
    RoomView get(String id);
    PresenceView presence(String id, String token);
    SessionView create(String player);
    SessionView join(String id, String player);
    RoomView move(String id, String token, long version, String from, String to, String promotion);
    RoomView resign(String id, String token, long version);
}
