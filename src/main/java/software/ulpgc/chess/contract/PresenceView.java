package software.ulpgc.chess.contract;

public record PresenceView(RoomView room, OpponentPresence opponentPresence) {
    public enum OpponentPresence { UNKNOWN, CONNECTED, DISCONNECTED }
}
