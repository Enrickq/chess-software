package software.ulpgc.chess.core.ports;
import software.ulpgc.chess.core.model.Position;

public interface PositionDeserializer { Position deserialize(String value); }
