package software.ulpgc.chess.backend.infrastructure.adapters.persistence;

import software.ulpgc.chess.backend.architecture.model.Credentials;
import software.ulpgc.chess.backend.architecture.model.Move;
import software.ulpgc.chess.backend.architecture.model.Player;
import software.ulpgc.chess.backend.architecture.model.Room;
import software.ulpgc.chess.backend.architecture.model.RoomStatus;
import software.ulpgc.chess.core.adapters.FenPositionDeserializer;
import software.ulpgc.chess.core.adapters.FenPositionSerializer;
import software.ulpgc.chess.core.model.Piece;
import software.ulpgc.chess.core.model.Square;
import software.ulpgc.chess.core.ports.PositionDeserializer;
import software.ulpgc.chess.core.ports.PositionSerializer;

import java.io.IOException;
import java.io.StringReader;
import java.io.StringWriter;
import java.io.UncheckedIOException;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Properties;
import java.util.stream.IntStream;

final class RoomFileFormat {
    private static final String SCHEMA = "2";
    private final PositionSerializer serializer = new FenPositionSerializer();
    private final PositionDeserializer deserializer = new FenPositionDeserializer();

    String write(Room room) {
        Properties fields = new Properties();
        fields.setProperty("schema", SCHEMA);
        fields.setProperty("id", room.id());
        fields.setProperty("white", room.white().name());
        fields.setProperty("black", room.black().name());
        fields.setProperty("status", room.status().name());
        fields.setProperty("position", serializer.serialize(room.position()));
        fields.setProperty("version", Long.toString(room.version()));
        fields.setProperty("createdAt", room.createdAt().toString());
        fields.setProperty("whiteTokenHash", room.credentials().white());
        fields.setProperty("blackTokenHash", room.credentials().black());
        fields.setProperty("moves", Integer.toString(room.moves().size()));
        room.moves().forEach(move -> write(fields, move));
        return text(fields);
    }

    Room read(String text) {
        Properties fields = parse(text);
        if (!SCHEMA.equals(fields.getProperty("schema")))
            throw new IllegalArgumentException("Formato de partida desconocido; se esperaba schema=" + SCHEMA);
        Player white = new Player(required(fields, "white"));
        Player black = new Player(required(fields, "black"));
        List<Move> moves = IntStream.range(0, Integer.parseInt(required(fields, "moves")))
                .mapToObj(index -> move(fields, index, index % 2 == 0 ? white : black)).toList();
        return new Room(required(fields, "id"), white, black, RoomStatus.valueOf(required(fields, "status")),
                deserializer.deserialize(required(fields, "position")), Long.parseLong(required(fields, "version")),
                Instant.parse(required(fields, "createdAt")), moves,
                new Credentials(required(fields, "whiteTokenHash"), required(fields, "blackTokenHash")));
    }

    private void write(Properties fields, Move move) {
        String key = "move." + (move.number() - 1) + ".";
        fields.setProperty(key + "from", move.from().toString());
        fields.setProperty(key + "to", move.to().toString());
        fields.setProperty(key + "promotion", move.promotion().map(piece -> String.valueOf(piece.symbol())).orElse(""));
        fields.setProperty(key + "position", serializer.serialize(move.position()));
        fields.setProperty(key + "at", move.at().toString());
    }

    private Move move(Properties fields, int index, Player player) {
        String key = "move." + index + ".";
        return new Move(index + 1, Square.of(required(fields, key + "from")), Square.of(required(fields, key + "to")),
                promotion(required(fields, key + "promotion")), player,
                deserializer.deserialize(required(fields, key + "position")), Instant.parse(required(fields, key + "at")));
    }

    private static Optional<Piece> promotion(String symbol) {
        return symbol.isEmpty() ? Optional.empty() : Optional.of(Piece.fromSymbol(symbol.charAt(0)));
    }

    private static String required(Properties fields, String key) {
        String value = fields.getProperty(key);
        if (value == null) throw new IllegalArgumentException("Campo persistido ausente: " + key);
        return value;
    }

    private static String text(Properties fields) {
        StringWriter writer = new StringWriter();
        try {
            fields.store(writer, null);
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
        return writer.toString();
    }

    private static Properties parse(String text) {
        Properties fields = new Properties();
        try {
            fields.load(new StringReader(text));
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
        return fields;
    }
}
