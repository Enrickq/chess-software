package software.ulpgc.chess.backend.architecture.model;

public record TurnClaim(String roomId, String token, long version) {
}
