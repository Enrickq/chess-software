package software.ulpgc.chess.frontend.infrastructure;

import software.ulpgc.chess.frontend.infrastructure.adapters.http.HttpChessService;
import software.ulpgc.chess.frontend.infrastructure.adapters.local.FileSessionStore;
import software.ulpgc.chess.frontend.infrastructure.adapters.swing.ChessPanel;
import software.ulpgc.chess.frontend.architecture.usecases.ChessController;
import software.ulpgc.chess.frontend.architecture.ports.SessionStore;

import javax.swing.*;
import java.awt.*;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.List;

public final class FrontendMain {
    private FrontendMain() {}
    public static void main(String[] args) {
        if (List.of(args).contains("--help")) {
            System.out.println("Uso: FrontendMain [--server http://127.0.0.1:8080] [--session-file ruta.chess-session]");
            return;
        }
        FrontendOptions options = FrontendOptions.parse(args);
        if (GraphicsEnvironment.isHeadless()) {
            System.err.println("El frontend necesita un escritorio gráfico. El backend y las pruebas funcionan sin pantalla.");
            return;
        }
        try {
            ChessController controller = controller(options);
            SwingUtilities.invokeLater(() -> open(controller));
        } catch (IllegalStateException e) {
            System.err.println(e.getMessage());
        }
    }

    private static ChessController controller(FrontendOptions options) {
        HttpChessService service = new HttpChessService(options.server());
        SessionStore store = options.sessionFile()
                .<SessionStore>map(file -> new FileSessionStore(file, options.server()))
                .orElse(SessionStore.TRANSIENT);
        return new ChessController(service, store);
    }

    private static void open(ChessController controller) {
        JFrame window = new JFrame("Chess Software · Salas y partidas");
        ChessPanel panel = new ChessPanel(controller);
        window.setContentPane(panel.component());
        window.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        window.setMinimumSize(new Dimension(1060, 720));
        window.pack();
        window.setLocationRelativeTo(null);
        window.addWindowListener(new WindowAdapter() {
            @Override public void windowClosed(WindowEvent e) { panel.stopPolling(); }
        });
        window.setVisible(true);
        panel.startPolling();
    }
}
