package software.ulpgc.chess.frontend.infrastructure.adapters.swing;

import software.ulpgc.chess.frontend.architecture.usecases.ChessController.View;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;
import java.util.List;
import java.util.function.BiConsumer;

final class GameArea {
    private final JLabel title = Theme.label("Empieza una partida", 25, Theme.INK);
    private final JLabel subtitle = Theme.label("Crea una sala o entra con su código.", 13, Theme.MUTED);
    private final JLabel opponent = Theme.label("", 13, Theme.MUTED);
    private final JTextField origin = new JTextField(3);
    private final JTextField destination = new JTextField(3);
    private final JButton move = Theme.button("Mover", Theme.Emphasis.PRIMARY);
    private final BoardPanel board;
    private final JPanel panel = new JPanel(new BorderLayout(0, 0));

    GameArea(BoardPanel board) {
        this.board = board;
        panel.setOpaque(false);
        panel.setBorder(new EmptyBorder(23, 8, 12, 8));
        panel.add(heading(), BorderLayout.NORTH);
        panel.add(board, BorderLayout.CENTER);
        panel.add(controls(), BorderLayout.SOUTH);
        destination.addActionListener(e -> move.doClick());
    }

    JComponent component() { return panel; }

    void onMove(BiConsumer<String, String> action) {
        move.addActionListener(e -> action.accept(typed(origin), typed(destination)));
    }

    void show(View view) {
        title.setText(ViewText.title(view));
        subtitle.setText(ViewText.subtitle(view));
        opponent.setText(ViewText.opponent(view));
    }

    void enable(boolean active) {
        for (JComponent component : List.of(move, origin, destination)) component.setEnabled(active);
    }

    void origin(String square) {
        origin.setText(square);
        destination.setText("");
        board.selected(square);
    }

    void destination(String square) { destination.setText(square); }

    void clear() {
        board.selected(null);
        origin.setText("");
        destination.setText("");
    }

    private JComponent heading() {
        JPanel heading = new JPanel(new GridLayout(0, 1, 0, 5));
        heading.setOpaque(false);
        heading.setBorder(new EmptyBorder(0, 18, 4, 0));
        heading.add(title);
        heading.add(subtitle);
        heading.add(opponent);
        return heading;
    }

    private JComponent controls() {
        JPanel controls = new JPanel(new FlowLayout(FlowLayout.CENTER, 8, 5));
        controls.setOpaque(false);
        controls.add(Theme.label("Origen", 12, Theme.MUTED));
        controls.add(origin);
        controls.add(Theme.label("Destino", 12, Theme.MUTED));
        controls.add(destination);
        controls.add(move);
        origin.setToolTipText("Casilla de origen, por ejemplo e2");
        destination.setToolTipText("Casilla de destino, por ejemplo e4");
        return controls;
    }

    private static String typed(JTextField field) { return field.getText().strip().toLowerCase(); }
}
