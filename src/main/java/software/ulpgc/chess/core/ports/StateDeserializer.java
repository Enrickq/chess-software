package software.ulpgc.chess.core.ports;
import software.ulpgc.chess.core.model.State;

public interface StateDeserializer { State deserialize(String value); }
