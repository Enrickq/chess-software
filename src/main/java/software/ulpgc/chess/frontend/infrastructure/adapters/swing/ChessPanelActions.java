package software.ulpgc.chess.frontend.infrastructure.adapters.swing;

import software.ulpgc.chess.frontend.architecture.usecases.ChessController;

import javax.swing.*;

final class ChessPanelActions {
    private final ChessPanel panel;
    private final ChessController controller;

    ChessPanelActions(ChessPanel panel) {
        this.panel = panel;
        this.controller = panel.controller();
    }

    void wire(Lobby lobby, GameArea game, MoveInput moves, RoomDetails details) {
        wireLobby(lobby);
        game.onMove(moves::submit);
        panel.boardComponent().onSquare(moves::select);
        details.onCopy(() -> panel.copy(details.code(), "Código copiado. Compártelo con tu rival.",
                "No se pudo copiar. Selecciona el código y cópialo manualmente."));
        details.onResign(this::resign);
        wireReplay(details.replay());
    }

    private void wireLobby(Lobby lobby) {
        Requests requests = panel.requests();
        lobby.onCreate(() -> {
            String name = lobby.playerName();
            requests.run(() -> controller.create(name), "Sala creada. Comparte el código y espera a tu rival.");
        });
        lobby.onJoin(() -> {
            String id = lobby.roomCode(), name = lobby.playerName();
            requests.run(() -> controller.join(id, name), "Has entrado en la sala.");
        });
        lobby.onWatch(() -> {
            String id = lobby.roomCode();
            requests.run(() -> controller.watch(id), "Sala abierta. Usa el historial para recorrer la partida.");
        });
        lobby.onResume(() -> requests.run(controller::resume, "Has recuperado tu plaza en la partida."));
        lobby.rooms().onRefresh(() -> requests.run(
                () -> controller.listRooms().thenCompose(ignored -> controller.refresh()), "Salas actualizadas."));
        lobby.rooms().onFilterChange(panel::refreshRooms);
    }

    private void wireReplay(Replay replay) {
        replay.onSelect(panel::showReplay);
        replay.onPrevious(() -> panel.showReplay(Math.max(0, panel.view().index() - 1)));
        replay.onNext(() -> panel.showReplay(Math.min(panel.view().room().moves().size(), panel.view().index() + 1)));
        replay.onLive(this::live);
        replay.onCopyFen(() -> panel.copy(panel.view().fen(), "FEN de la posición visible copiado.",
                "No se pudo copiar el FEN. Vuelve a intentarlo."));
        replay.onFlip(panel::flip);
    }

    private void live() {
        controller.live();
        panel.clearSelection();
        panel.loadView();
        panel.messages().info("Vista en directo. Selecciona origen y destino para mover.");
    }

    private void resign() {
        int answer = panel.requests().whileDialog(() -> JOptionPane.showConfirmDialog(panel.component(),
                "¿Abandonar la partida? La victoria será para tu rival.", "Abandonar partida",
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE));
        if (answer == JOptionPane.YES_OPTION)
            panel.requests().run(controller::resign, "Has abandonado la partida. El historial sigue disponible.");
    }
}
