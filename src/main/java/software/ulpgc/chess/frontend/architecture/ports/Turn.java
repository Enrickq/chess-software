package software.ulpgc.chess.frontend.architecture.ports;

public record Turn(String roomId, String token, long version) {
}
