package software.ulpgc.chess.backend.architecture.model;

import software.ulpgc.chess.core.model.Color;

public record Seat(Room room, String token, Color color) {
}
