package software.ulpgc.chess.frontend.infrastructure.adapters.swing;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

final class HeaderBar {
    private final JLabel connection = Theme.label("Conexión pendiente", 12, new Color(216, 231, 233));
    private final JPanel panel = new JPanel(new BorderLayout());

    HeaderBar() {
        panel.setBackground(Theme.INK);
        panel.setBorder(new EmptyBorder(18, 24, 18, 24));
        JPanel identity = new JPanel(new GridLayout(2, 1, 0, 3));
        identity.setOpaque(false);
        identity.add(Theme.label("CHESS / SOFTWARE", 22, Color.WHITE));
        identity.add(Theme.label("Juega, comparte y recorre cada movimiento", 12, new Color(197, 217, 221)));
        panel.add(identity, BorderLayout.WEST);
        panel.add(connection, BorderLayout.EAST);
    }

    JComponent component() { return panel; }

    void connection(String status) { connection.setText(status); }
}
