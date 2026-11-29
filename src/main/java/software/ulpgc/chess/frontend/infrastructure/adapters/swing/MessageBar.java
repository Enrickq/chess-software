package software.ulpgc.chess.frontend.infrastructure.adapters.swing;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

final class MessageBar {
    private final JTextArea message = new JTextArea("Escribe tu nombre para crear una sala. También puedes observar una partida.");
    private final JPanel panel = new JPanel(new BorderLayout());

    MessageBar() {
        panel.setBackground(new Color(231, 239, 237));
        panel.setBorder(new EmptyBorder(12, 22, 12, 22));
        message.setEditable(false);
        message.setFocusable(false);
        message.setLineWrap(true);
        message.setWrapStyleWord(true);
        message.setRows(2);
        message.setOpaque(false);
        message.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
        message.setForeground(Theme.INK);
        panel.add(message);
    }

    JComponent component() { return panel; }

    void info(String text) { show(text, Theme.INK); }

    void error(String text) { show(text, Theme.ERROR); }

    private void show(String text, Color color) {
        message.setForeground(color);
        message.setText(text);
    }
}
