package software.ulpgc.chess.frontend.infrastructure.adapters.swing;

import software.ulpgc.chess.contract.RoomView;
import software.ulpgc.chess.frontend.architecture.usecases.ChessController.View;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

final class RoomDetails {
    private final JLabel phase = Theme.label("SIN SALA", 12, Theme.TEAL);
    private final JLabel whitePlayer = Theme.label("Blancas · —", 14, Theme.INK);
    private final JLabel blackPlayer = Theme.label("Negras · —", 14, Theme.INK);
    private final JTextField code = new JTextField();
    private final JButton copy = Theme.button("Copiar código", Theme.Emphasis.SECONDARY);
    private final JButton resign = Theme.button("Abandonar partida", Theme.Emphasis.SECONDARY);
    private final Replay replay = new Replay();
    private final JPanel panel = Theme.column(292, new EmptyBorder(23, 16, 15, 20));

    RoomDetails() {
        panel.add(Theme.label("02  TU SALA", 12, Theme.TEAL));
        panel.add(Box.createVerticalStrut(15));
        panel.add(phase);
        panel.add(Box.createVerticalStrut(10));
        panel.add(whitePlayer);
        panel.add(Box.createVerticalStrut(8));
        panel.add(blackPlayer);
        panel.add(Box.createVerticalStrut(15));
        code.setEditable(false);
        code.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 10));
        Theme.field(panel, code);
        panel.add(copy);
        panel.add(Box.createVerticalStrut(23));
        replay.addTo(panel);
        panel.add(Box.createVerticalStrut(12));
        panel.add(resign);
    }

    JComponent component() { return panel; }

    Replay replay() { return replay; }

    String code() { return code.getText(); }

    void onCopy(Runnable action) { copy.addActionListener(e -> action.run()); }

    void onResign(Runnable action) { resign.addActionListener(e -> action.run()); }

    void show(View view) {
        RoomView room = view.room();
        phase.setText(ViewText.phase(view));
        code.setText(room == null ? "" : room.id());
        code.setCaretPosition(0);
        code.setToolTipText(room == null ? "" : room.id());
        whitePlayer.setText("Blancas · " + (room == null ? "—" : room.white()));
        blackPlayer.setText("Negras · " + (room == null || room.black().isBlank() ? "Esperando rival" : room.black()));
        whitePlayer.setToolTipText(whitePlayer.getText());
        blackPlayer.setToolTipText(blackPlayer.getText());
        replay.show(view);
    }

    void enable(boolean idle, View view) {
        copy.setEnabled(view.room() != null);
        resign.setEnabled(idle && view.canResign());
        replay.enable(idle, view);
    }
}
