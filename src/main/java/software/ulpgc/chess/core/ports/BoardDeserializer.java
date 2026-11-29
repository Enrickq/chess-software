package software.ulpgc.chess.core.ports;
import software.ulpgc.chess.core.model.Board;

public interface BoardDeserializer { Board deserialize(String value); }
