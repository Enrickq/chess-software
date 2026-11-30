package software.ulpgc.chess.backend.architecture.model;

import software.ulpgc.chess.core.model.Color;

public enum RoomStatus {
    WAITING, ACTIVE, WHITE_WON, BLACK_WON, DRAW;

    public static RoomStatus wonBy(Color color) {
        return color == Color.White ? WHITE_WON : BLACK_WON;
    }

    public boolean isWaiting() {
        return this == WAITING;
    }

    public boolean isActive() {
        return this == ACTIVE;
    }

    public boolean isOpen() {
        return isWaiting() || isActive();
    }
}
