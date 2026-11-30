package software.ulpgc.chess.frontend.infrastructure.adapters.swing;

import software.ulpgc.chess.contract.RoomView;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

final class RoomCell implements ListCellRenderer<RoomView> {
    private final DefaultListCellRenderer base = new DefaultListCellRenderer();

    @Override
    public Component getListCellRendererComponent(JList<? extends RoomView> list, RoomView room, int index, boolean selected, boolean focused) {
        JLabel label = (JLabel) base.getListCellRendererComponent(list, room, index, selected, focused);
        label.setText(textOf(room));
        label.setBorder(new EmptyBorder(6, 8, 6, 8));
        label.setForeground(Theme.INK);
        label.setBackground(selected ? Theme.SELECTION : new Color(247, 249, 249));
        return label;
    }

    private static String textOf(RoomView room) {
        return "<html><b>" + escaped(room.white()) + "</b><br><span style='font-size:10px'>"
                + escaped(RoomStatusText.of(room.status())) + " · " + room.moves().size() + " jugadas</span>"
                + "<br><span style='font-size:9px'>" + escaped(shortId(room.id())) + "…</span></html>";
    }

    private static String shortId(String id) { return id.substring(0, Math.min(18, id.length())); }

    private static String escaped(String value) {
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
