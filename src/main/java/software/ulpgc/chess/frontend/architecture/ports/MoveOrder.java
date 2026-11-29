package software.ulpgc.chess.frontend.architecture.ports;

public record MoveOrder(String from, String to, String promotion) {
    public MoveOrder {
        promotion = promotion == null ? "" : promotion;
    }
}
