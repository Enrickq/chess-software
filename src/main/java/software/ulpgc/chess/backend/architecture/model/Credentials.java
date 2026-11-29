package software.ulpgc.chess.backend.architecture.model;

public record Credentials(String white, String black) {
    public static Credentials of(String white) {
        return new Credentials(white, "");
    }

    public Credentials withBlack(String black) {
        return new Credentials(white, black);
    }
}
