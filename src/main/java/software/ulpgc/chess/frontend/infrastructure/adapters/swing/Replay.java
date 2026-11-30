package software.ulpgc.chess.frontend.infrastructure.adapters.swing;

import software.ulpgc.chess.frontend.architecture.usecases.ChessController.View;

import javax.swing.*;
import java.awt.*;
import java.util.List;
import java.util.function.IntConsumer;

final class Replay {
    private final JLabel label = Theme.label("Posición inicial", 12, Theme.MUTED);
    private final JSlider slider = new JSlider(0, 0, 0);
    private final DefaultListModel<String> lines = new DefaultListModel<>();
    private final JList<String> history = new JList<>(lines);
    private final JButton previous = Theme.button("←", Theme.Emphasis.SECONDARY);
    private final JButton next = Theme.button("→", Theme.Emphasis.SECONDARY);
    private final JButton live = Theme.button("En directo", Theme.Emphasis.PRIMARY);
    private final JButton copyFen = Theme.button("Copiar FEN", Theme.Emphasis.SECONDARY);
    private final JButton flip = Theme.button("Girar tablero", Theme.Emphasis.SECONDARY);
    private boolean updating;

    Replay() {
        slider.setOpaque(false);
        slider.setAlignmentX(Component.LEFT_ALIGNMENT);
        slider.setMaximumSize(new Dimension(Integer.MAX_VALUE, 34));
        slider.getAccessibleContext().setAccessibleName("Posición del historial");
        previous.setToolTipText("Posición anterior");
        next.setToolTipText("Posición siguiente");
        copyFen.setToolTipText("Copia la posición que estás viendo, también desde el historial");
        flip.setToolTipText("Cambia la orientación en esta ventana");
        history.setFont(new Font(Font.SANS_SERIF, Font.PLAIN, 13));
        history.setFixedCellHeight(29);
        history.setSelectionBackground(Theme.SELECTION);
        history.setSelectionForeground(Theme.INK);
    }

    void addTo(JPanel panel) {
        panel.add(Theme.label("03  HISTORIAL INTERACTIVO", 12, Theme.TEAL));
        panel.add(Box.createVerticalStrut(10));
        panel.add(label);
        panel.add(slider);
        panel.add(buttons(previous, next, live));
        panel.add(Box.createVerticalStrut(6));
        panel.add(buttons(copyFen, flip));
        panel.add(Box.createVerticalStrut(10));
        panel.add(Theme.scroll(history));
    }

    void onSelect(IntConsumer action) {
        slider.addChangeListener(e -> { if (!updating) action.accept(slider.getValue()); });
        history.addListSelectionListener(e -> {
            if (!updating && !e.getValueIsAdjusting() && history.getSelectedIndex() >= 0) action.accept(history.getSelectedIndex());
        });
    }

    void onPrevious(Runnable action) { previous.addActionListener(e -> action.run()); }

    void onNext(Runnable action) { next.addActionListener(e -> action.run()); }

    void onLive(Runnable action) { live.addActionListener(e -> action.run()); }

    void onCopyFen(Runnable action) { copyFen.addActionListener(e -> action.run()); }

    void onFlip(Runnable action) { flip.addActionListener(e -> action.run()); }

    void show(View view) {
        updating = true;
        try {
            slider.setMaximum(view.room() == null ? 0 : view.room().moves().size());
            slider.setValue(view.index());
            label.setText(ViewText.replay(view));
            lines.clear();
            ViewText.history(view.room()).forEach(lines::addElement);
            history.setSelectedIndex(view.index());
            history.ensureIndexIsVisible(view.index());
        } finally {
            updating = false;
        }
    }

    void enable(boolean idle, View view) {
        boolean usable = idle && view.room() != null;
        for (JComponent component : List.of(copyFen, flip, slider, history)) component.setEnabled(usable);
        previous.setEnabled(usable && view.index() > 0);
        next.setEnabled(usable && view.index() < view.room().moves().size());
        live.setEnabled(usable && !view.live());
    }

    private static JPanel buttons(JButton... buttons) {
        JPanel row = Theme.row(buttons.length);
        for (JButton button : buttons) row.add(button);
        return row;
    }
}
