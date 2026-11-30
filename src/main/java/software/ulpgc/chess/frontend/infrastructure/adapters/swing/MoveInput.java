package software.ulpgc.chess.frontend.infrastructure.adapters.swing;

import software.ulpgc.chess.core.model.Piece;
import software.ulpgc.chess.frontend.architecture.usecases.ChessController.View;

import java.util.Optional;

final class MoveInput {
    private final ChessPanel panel;
    private final GameArea game;
    private String selected;

    MoveInput(ChessPanel panel, GameArea game) {
        this.panel = panel;
        this.game = game;
    }

    void select(String square) {
        if (unavailable()) return;
        Piece piece = panel.boardComponent().pieceAt(square);
        boolean own = piece != null && piece.isWhite() == panel.view().color().equals("White");
        if (selected != null && !own) {
            game.destination(square);
            submit(selected, square);
        } else if (own) {
            selected = square;
            game.origin(square);
            panel.messages().info("Origen " + square + ". Selecciona la casilla de destino.");
        } else {
            panel.messages().info("Selecciona una pieza de tu color.");
        }
    }

    void submit(String from, String to) {
        if (unavailable()) return;
        if (!from.matches("[a-h][1-8]") || !to.matches("[a-h][1-8]")) {
            panel.messages().error("Escribe dos casillas válidas, por ejemplo e2 y e4.");
            return;
        }
        promotionFor(from, to).ifPresent(piece -> panel.requests().run(
                () -> panel.controller().move(from, to, piece), "Movimiento registrado: " + from + " → " + to + "."));
    }

    void clear() {
        selected = null;
        game.clear();
    }

    private boolean unavailable() {
        if (panel.requests().busy()) return true;
        View view = panel.view();
        if (view.canPlay()) return false;
        panel.messages().info(ViewText.moveUnavailable(view));
        return true;
    }

    private Optional<String> promotionFor(String from, String to) {
        Piece piece = panel.boardComponent().pieceAt(from);
        boolean promotes = piece != null && piece.isPawn() && (to.endsWith("8") || to.endsWith("1"));
        return promotes ? panel.requests().whileDialog(() -> PromotionDialog.ask(panel.component())) : Optional.of("");
    }
}
