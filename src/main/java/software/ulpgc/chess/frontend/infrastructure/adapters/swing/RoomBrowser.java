package software.ulpgc.chess.frontend.infrastructure.adapters.swing;

import software.ulpgc.chess.contract.RoomView;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.IntStream;
import java.util.stream.Stream;

final class RoomBrowser {
    private final JTextField search = new JTextField(14);
    private final JComboBox<RoomFilter.Status> status = new JComboBox<>(RoomFilter.Status.values());
    private final JLabel results = Theme.label("0 salas", 12, Theme.MUTED);
    private final DefaultListModel<RoomView> model = new DefaultListModel<>();
    private final JList<RoomView> list = new JList<>(model);
    private final JButton refresh = Theme.button("Actualizar salas", Theme.Emphasis.SECONDARY);
    private boolean updating;

    RoomBrowser(Consumer<String> onPick) {
        search.setToolTipText("Busca por nombre de jugador o código");
        status.setName("roomStatus");
        status.getAccessibleContext().setAccessibleName("Estado de la sala");
        status.setAlignmentX(Component.LEFT_ALIGNMENT);
        status.setMaximumSize(new Dimension(Integer.MAX_VALUE, 28));
        list.setName("roomList");
        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.setFixedCellHeight(70);
        list.setCellRenderer(new RoomCell());
        list.setBackground(new Color(247, 249, 249));
        list.addListSelectionListener(e -> {
            if (!updating && !e.getValueIsAdjusting() && list.getSelectedValue() != null) onPick.accept(list.getSelectedValue().id());
        });
    }

    void addTo(JPanel panel) {
        JLabel title = Theme.label("Buscar salas", 13, Theme.INK);
        title.setLabelFor(search);
        panel.add(title);
        Theme.field(panel, search);
        panel.add(status);
        panel.add(Box.createVerticalStrut(6));
        panel.add(results);
        panel.add(Box.createVerticalStrut(6));
        panel.add(Theme.scroll(list));
        panel.add(Box.createVerticalStrut(10));
        panel.add(refresh);
    }

    void onRefresh(Runnable action) { refresh.addActionListener(e -> action.run()); }

    void onFilterChange(Runnable action) {
        search.getDocument().addDocumentListener(new DocumentListener() {
            @Override public void insertUpdate(DocumentEvent e) { action.run(); }
            @Override public void removeUpdate(DocumentEvent e) { action.run(); }
            @Override public void changedUpdate(DocumentEvent e) { action.run(); }
        });
        status.addActionListener(e -> action.run());
    }

    void show(List<RoomView> rooms, RoomView current) {
        RoomView selected = list.getSelectedValue();
        updating = true;
        try {
            model.clear();
            visible(rooms, current).forEach(model::addElement);
            if (selected != null) reselect(selected.id());
            results.setText(count(model.getSize()));
        } finally {
            updating = false;
        }
    }

    void enable(boolean idle) {
        for (JComponent component : List.of(search, status, list, refresh)) component.setEnabled(idle);
    }

    private List<RoomView> visible(List<RoomView> rooms, RoomView current) {
        RoomFilter filter = new RoomFilter(search.getText(), status.getItemAt(status.getSelectedIndex()));
        List<RoomView> listed = rooms.stream().map(room -> isCurrent(room, current) ? current : room).toList();
        boolean missing = current != null && listed.stream().noneMatch(room -> isCurrent(room, current));
        List<RoomView> all = missing ? Stream.concat(listed.stream(), Stream.of(current)).toList() : listed;
        return all.stream().filter(filter::matches).toList();
    }

    private void reselect(String id) {
        IntStream.range(0, model.size()).filter(index -> model.get(index).id().equals(id)).findFirst()
                .ifPresent(list::setSelectedIndex);
    }

    private static boolean isCurrent(RoomView room, RoomView current) {
        return current != null && current.id().equals(room.id());
    }

    private static String count(int matches) {
        return switch (matches) {
            case 0 -> "Sin resultados";
            case 1 -> "1 sala";
            default -> matches + " salas";
        };
    }
}
