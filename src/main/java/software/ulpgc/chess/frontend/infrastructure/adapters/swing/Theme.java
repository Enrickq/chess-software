package software.ulpgc.chess.frontend.infrastructure.adapters.swing;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

final class Theme {
    static final Color INK = new Color(25, 47, 56);
    static final Color TEAL = new Color(27, 112, 103);
    static final Color MUTED = new Color(93, 109, 115);
    static final Color ERROR = new Color(155, 49, 43);
    static final Color SELECTION = new Color(217, 235, 228);
    static final Color BORDER = new Color(223, 230, 230);

    private Theme() {}

    static JLabel label(String text, int size, Color color) {
        JLabel label = new JLabel(text);
        label.setFont(new Font(Font.SANS_SERIF, size >= 20 || size == 12 ? Font.BOLD : Font.PLAIN, size));
        label.setForeground(color);
        label.setAlignmentX(Component.LEFT_ALIGNMENT);
        return label;
    }

    enum Emphasis {
        PRIMARY(Color.WHITE, TEAL, TEAL),
        SECONDARY(TEAL, new Color(233, 242, 239), new Color(211, 226, 220));

        private final Color text, background, border;

        Emphasis(Color text, Color background, Color border) {
            this.text = text;
            this.background = background;
            this.border = border;
        }
    }

    static JButton button(String text, Emphasis emphasis) {
        JButton button = new JButton(text);
        button.setFont(new Font(Font.SANS_SERIF, Font.BOLD, 12));
        button.setForeground(emphasis.text);
        button.setBackground(emphasis.background);
        button.setFocusPainted(true);
        button.setOpaque(true);
        button.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(emphasis.border), new EmptyBorder(8, 10, 8, 10)));
        button.setAlignmentX(Component.LEFT_ALIGNMENT);
        button.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        return button;
    }

    static JPanel column(int width, EmptyBorder border) {
        JPanel panel = new JPanel();
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBackground(Color.WHITE);
        panel.setPreferredSize(new Dimension(width, 610));
        panel.setBorder(border);
        return panel;
    }

    static JPanel row(int columns) {
        JPanel row = new JPanel(new GridLayout(1, columns, 6, 0));
        row.setOpaque(false);
        row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        row.setAlignmentX(Component.LEFT_ALIGNMENT);
        return row;
    }

    static JScrollPane scroll(JComponent content) {
        JScrollPane scroll = new JScrollPane(content);
        scroll.setAlignmentX(Component.LEFT_ALIGNMENT);
        scroll.setBorder(BorderFactory.createLineBorder(BORDER));
        return scroll;
    }

    static void field(JPanel panel, JTextField field) {
        field.setMaximumSize(new Dimension(Integer.MAX_VALUE, 33));
        field.setPreferredSize(new Dimension(190, 33));
        field.setAlignmentX(Component.LEFT_ALIGNMENT);
        panel.add(Box.createVerticalStrut(6));
        panel.add(field);
        panel.add(Box.createVerticalStrut(9));
    }
}
