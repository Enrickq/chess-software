package software.ulpgc.chess.frontend.infrastructure.adapters.swing;

import javax.swing.*;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.function.Consumer;
import java.util.function.Supplier;

final class Requests {
    private final HeaderBar header;
    private final MessageBar messages;
    private Runnable onStart = () -> {};
    private Consumer<Boolean> onFinish = ignored -> {};
    private boolean busy;
    private boolean dialogOpen;

    Requests(HeaderBar header, MessageBar messages) {
        this.header = header;
        this.messages = messages;
    }

    void listen(Runnable onStart, Consumer<Boolean> onFinish) {
        this.onStart = onStart;
        this.onFinish = onFinish;
    }

    boolean busy() { return busy; }

    boolean dialogOpen() { return dialogOpen; }

    void run(Supplier<CompletableFuture<Void>> action, String success) {
        if (busy) return;
        busy = true;
        onStart.run();
        try {
            action.get().whenCompleteAsync((ignored, failure) -> finish(success, failure), SwingUtilities::invokeLater);
        } catch (RuntimeException failure) {
            finish(success, failure);
        }
    }

    <T> T whileDialog(Supplier<T> dialog) {
        dialogOpen = true;
        try {
            return dialog.get();
        } finally {
            dialogOpen = false;
        }
    }

    private void finish(String success, Throwable failure) {
        busy = false;
        try {
            if (failure == null) succeeded(success);
            else failed(rootOf(failure));
        } finally {
            onFinish.accept(failure == null && success != null);
        }
    }

    private void succeeded(String success) {
        header.connection("● Servidor conectado");
        if (success != null) messages.info(success);
    }

    private void failed(Throwable failure) {
        header.connection("● Última petición fallida");
        messages.error(failure.getMessage() == null ? "No se pudo completar la operación." : failure.getMessage());
    }

    private static Throwable rootOf(Throwable failure) {
        Throwable root = failure;
        while (root instanceof CompletionException && root.getCause() != null) root = root.getCause();
        return root;
    }
}
