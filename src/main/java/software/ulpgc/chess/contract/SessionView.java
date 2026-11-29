package software.ulpgc.chess.contract;

public record SessionView(RoomView room, String token, String color) {}
