package software.ulpgc.chess.backend.architecture.model;

public record Player(String name) {
    public static final Player NOBODY = new Player("");

    public boolean sameNameAs(Player other) {
        return name.equalsIgnoreCase(other.name);
    }
}
