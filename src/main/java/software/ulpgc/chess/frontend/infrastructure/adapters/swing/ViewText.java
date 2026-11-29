package software.ulpgc.chess.frontend.infrastructure.adapters.swing;

import software.ulpgc.chess.contract.MoveView;
import software.ulpgc.chess.contract.RoomView;
import software.ulpgc.chess.frontend.architecture.usecases.ChessController.View;

import java.util.List;
import java.util.stream.Stream;

final class ViewText {
    private ViewText() {}

    static String title(View view) {
        if (view.room() == null) return "Empieza una partida";
        return view.live() ? "Tablero en directo" : "Explora la partida";
    }

    static String phase(View view) {
        return view.room() == null ? "SIN SALA" : RoomStatusText.of(view.room().status()).toUpperCase();
    }

    static String subtitle(View view) {
        if (view.room() == null) return "Crea una sala o entra con su código.";
        String role = view.participant() ? "Juegas con " + colorName(view.color()) : "Modo espectador";
        String[] fields = view.fen().strip().split("\\s+");
        if (fields.length < 2 || !(fields[1].equals("w") || fields[1].equals("b"))) return role + " · Turno no disponible";
        String turn = fields[1].equals("b") ? "negras" : "blancas";
        return role + " · " + (view.live() ? "Turno de " : "Posición: turno de ") + turn;
    }

    static String opponent(View view) {
        if (view.room() == null || !view.room().status().equals("ACTIVE") || !view.participant()) return "";
        return switch (view.opponentPresence()) {
            case UNKNOWN -> "Comprobando conexión del rival…";
            case CONNECTED -> "Rival conectado";
            case DISCONNECTED -> "Rival desconectado";
        };
    }

    static String replay(View view) {
        int size = view.room() == null ? 0 : view.room().moves().size();
        return (view.live() ? "En directo" : "Reproducción") + " · " + view.index() + " / " + size + " jugadas";
    }

    static List<String> history(RoomView room) {
        Stream<String> moves = room == null ? Stream.empty() : room.moves().stream().map(ViewText::line);
        return Stream.concat(Stream.of("0   Posición inicial"), moves).toList();
    }

    static String moveUnavailable(View view) {
        if (view.room() == null) return "Primero crea una sala o únete a una partida.";
        if (!view.live()) return "Estás revisando el historial. Pulsa «En directo» para volver a la posición actual.";
        if (!view.participant()) return "Estás viendo la partida como espectador. No puedes mover piezas.";
        if (view.room().status().equals("WAITING")) return "Espera a que otro jugador se una a la sala.";
        if (!view.room().status().equals("ACTIVE")) return "La partida ha terminado. Puedes consultar su historial.";
        return "No puedes mover con el turno actual. Espera tu turno o actualiza la sala.";
    }

    private static String line(MoveView move) {
        String promotion = move.promotion().isBlank() ? "" : " = " + move.promotion().toUpperCase();
        return move.number() + "   " + move.from() + " → " + move.to() + promotion + "   · " + move.player();
    }

    private static String colorName(String color) { return color.equals("White") ? "blancas" : "negras"; }
}
