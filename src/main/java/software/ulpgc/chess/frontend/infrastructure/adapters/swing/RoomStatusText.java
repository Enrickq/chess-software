package software.ulpgc.chess.frontend.infrastructure.adapters.swing;

final class RoomStatusText {
    private RoomStatusText() {}

    static String of(String state) {
        return switch (state) {
            case "WAITING" -> "Esperando rival";
            case "ACTIVE" -> "Partida en juego";
            case "WHITE_WON" -> "Victoria de blancas";
            case "BLACK_WON" -> "Victoria de negras";
            case "DRAW" -> "Tablas por ahogado";
            default -> state;
        };
    }
}
