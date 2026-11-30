package software.ulpgc.chess.frontend.infrastructure.adapters.swing;

import javax.swing.*;
import javax.swing.border.EmptyBorder;

final class Lobby {
    private final JTextField player = new JTextField(14);
    private final JTextField invitation = new JTextField(14);
    private final JButton create = Theme.button("Crear sala", Theme.Emphasis.PRIMARY);
    private final JButton join = Theme.button("Unirme", Theme.Emphasis.PRIMARY);
    private final JButton watch = Theme.button("Observar", Theme.Emphasis.SECONDARY);
    private final JButton resume = Theme.button("Reanudar partida", Theme.Emphasis.SECONDARY);
    private final RoomBrowser browser = new RoomBrowser(invitation::setText);
    private final JPanel panel = Theme.column(245, new EmptyBorder(23, 20, 15, 18));

    Lobby() {
        panel.add(Theme.label("01  ENTRA A JUGAR", 12, Theme.TEAL));
        panel.add(Box.createVerticalStrut(16));
        panel.add(Theme.label("Tu nombre", 13, Theme.INK));
        Theme.field(panel, player);
        player.setToolTipText("Nombre visible para los demás jugadores");
        panel.add(create);
        panel.add(Box.createVerticalStrut(22));
        panel.add(Theme.label("Código de sala", 13, Theme.INK));
        Theme.field(panel, invitation);
        invitation.setToolTipText("Pega el código compartido o selecciona una sala de la lista");
        JPanel choices = Theme.row(2);
        choices.add(join);
        choices.add(watch);
        panel.add(choices);
        resume.setToolTipText("Vuelve a tu última sala con el mismo color.");
        panel.add(resume);
        panel.add(Box.createVerticalStrut(23));
        browser.addTo(panel);
    }

    JComponent component() { return panel; }

    RoomBrowser rooms() { return browser; }

    String playerName() { return player.getText(); }

    String roomCode() { return invitation.getText().strip(); }

    void onCreate(Runnable action) { create.addActionListener(e -> action.run()); }

    void onJoin(Runnable action) { join.addActionListener(e -> action.run()); }

    void onWatch(Runnable action) { watch.addActionListener(e -> action.run()); }

    void onResume(Runnable action) { resume.addActionListener(e -> action.run()); }

    void enable(boolean idle, boolean canResume) {
        create.setEnabled(idle);
        join.setEnabled(idle);
        watch.setEnabled(idle);
        resume.setVisible(canResume);
        resume.setEnabled(idle && canResume);
        browser.enable(idle);
    }
}
