package software.ulpgc.chess.frontend.infrastructure.adapters.swing;

import software.ulpgc.chess.contract.MoveView;
import software.ulpgc.chess.frontend.architecture.usecases.ChessController;

import javax.swing.*;
import java.awt.*;
import java.awt.datatransfer.StringSelection;
import java.util.Objects;
import java.util.function.Consumer;

public final class ChessPanel {
    private final JPanel panel = new JPanel(new BorderLayout(0, 0));
    private final ChessController controller;
    private final Consumer<String> clipboard;
    private final BoardPanel board = new BoardPanel();
    private final HeaderBar header = new HeaderBar();
    private final Lobby lobby = new Lobby();
    private final GameArea game = new GameArea(board);
    private final RoomDetails details = new RoomDetails();
    private final MessageBar messages = new MessageBar();
    private final MoveInput moves = new MoveInput(this, game);
    private final Requests requests;
    private final Timer timer;
    private boolean flipped;
    private ChessController.View view;

    public ChessPanel(ChessController controller) {
        this(controller, text -> Toolkit.getDefaultToolkit().getSystemClipboard().setContents(new StringSelection(text), null));
    }

    public ChessPanel(ChessController controller, Consumer<String> clipboard) {
        this.controller = controller;
        this.clipboard = clipboard;
        this.requests = new Requests(header, messages);
        requests.listen(this::updateEnabled, this::afterRequest);
        panel.setBackground(new Color(246, 248, 248));
        panel.setPreferredSize(new Dimension(1180, 790));
        panel.add(header.component(), BorderLayout.NORTH);
        panel.add(lobby.component(), BorderLayout.WEST);
        panel.add(game.component(), BorderLayout.CENTER);
        panel.add(details.component(), BorderLayout.EAST);
        panel.add(messages.component(), BorderLayout.SOUTH);
        timer = new Timer(2000, e -> { if (!requests.dialogOpen()) requests.run(controller::refresh, null); });
        new ChessPanelActions(this).wire(lobby, game, moves, details);
        controller.add(changed -> SwingUtilities.invokeLater(() -> show(changed)));
        loadView();
    }

    public void startPolling() {
        requests.run(() -> controller.listRooms().thenCompose(ignored -> controller.refresh()), "Conectado. Elige una sala o crea la tuya.");
        timer.start();
    }

    public void stopPolling() { timer.stop(); }

    public JComponent component() { return panel; }

    public BoardPanel boardComponent() { return board; }

    public void loadView(String connectionStatus, String notice) {
        loadView();
        header.connection(connectionStatus);
        messages.info(notice);
    }

    public void loadView() {
        show(controller.view());
    }

    private void show(ChessController.View next) {
        ChessController.View previous = view;
        view = next;
        if (!view.canPlay() || changed(previous)) clearSelection();
        lobby.rooms().show(controller.rooms(), view.room());
        game.show(view);
        details.show(view);
        renderBoard();
        updateEnabled();
    }

    ChessController controller() { return controller; }

    ChessController.View view() { return view; }

    Requests requests() { return requests; }

    MessageBar messages() { return messages; }

    void copy(String text, String done, String failed) {
        try {
            clipboard.accept(text);
            messages.info(done);
        } catch (RuntimeException ex) {
            messages.error(failed);
        }
    }

    void flip() {
        flipped = !flipped;
        renderBoard();
    }

    void refreshRooms() {
        if (!requests.busy()) lobby.rooms().show(controller.rooms(), view.room());
    }

    void showReplay(int index) {
        if (requests.busy() || view.room() == null) return;
        controller.replayAt(index);
        clearSelection();
        loadView();
        messages.info("Reproducción del historial. La partida continúa actualizándose; pulsa «En directo» para jugar.");
    }

    void clearSelection() { moves.clear(); }

    private boolean changed(ChessController.View previous) {
        if (previous == null) return false;
        return !Objects.equals(roomId(previous), roomId(view)) || !Objects.equals(previous.fen(), view.fen());
    }

    private static String roomId(ChessController.View view) { return view.room() == null ? null : view.room().id(); }

    private void afterRequest(boolean completedAction) {
        if (completedAction) clearSelection();
        updateEnabled();
    }

    private void renderBoard() {
        MoveView last = view.index() == 0 ? null : view.room().moves().get(view.index() - 1);
        boolean reversed = view.color().equals("Black") != flipped;
        board.display(view.fen(), reversed, last == null ? null : last.from(), last == null ? null : last.to());
    }

    private void updateEnabled() {
        if (view == null) return;
        boolean idle = !requests.busy();
        lobby.enable(idle, controller.canResume());
        game.enable(idle && view.canPlay());
        details.enable(idle, view);
    }
}
