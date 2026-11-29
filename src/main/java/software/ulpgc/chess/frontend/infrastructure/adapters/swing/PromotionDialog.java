package software.ulpgc.chess.frontend.infrastructure.adapters.swing;

import javax.swing.*;
import java.awt.*;
import java.util.Optional;

final class PromotionDialog {
    private static final String[] NAMES = {"Dama", "Torre", "Alfil", "Caballo"};
    private static final String[] CODES = {"q", "r", "b", "n"};

    private PromotionDialog() {}

    static Optional<String> ask(Component parent) {
        int answer = JOptionPane.showOptionDialog(parent, "Elige la pieza de promoción.", "Promoción del peón",
                JOptionPane.DEFAULT_OPTION, JOptionPane.QUESTION_MESSAGE, null, NAMES, NAMES[0]);
        return answer < 0 ? Optional.empty() : Optional.of(CODES[answer]);
    }
}
