package software.ulpgc.chess.frontend.infrastructure;

import java.net.URI;
import java.nio.file.Path;
import java.util.Optional;

record FrontendOptions(URI server, Optional<Path> sessionFile) {
    static FrontendOptions parse(String[] args) {
        String server = "http://127.0.0.1:8080";
        Path sessionFile = null;
        for (int i = 0; i < args.length; i++) {
            if (args[i].equals("--server") && i + 1 < args.length) server = args[++i];
            else if (args[i].equals("--session-file") && i + 1 < args.length) sessionFile = Path.of(args[++i]);
            else throw new IllegalArgumentException("Argumento desconocido o incompleto: " + args[i]);
        }
        return new FrontendOptions(URI.create(server), Optional.ofNullable(sessionFile));
    }
}
