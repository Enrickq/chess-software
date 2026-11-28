package software.ulpgc.chess.backend.architecture.usecases;

import software.ulpgc.chess.backend.architecture.model.Presence;
import software.ulpgc.chess.core.model.Color;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;

public final class PresenceTracker {
    private static final Duration TIMEOUT = Duration.ofSeconds(12);
    private final Clock clock;
    private final Instant startedAt;
    private final Map<String, Map<Color, Instant>> lastSeen = new HashMap<>();

    public PresenceTracker(Clock clock) {
        this.clock = clock;
        this.startedAt = clock.instant();
    }

    public void seen(String roomId, Color color) {
        lastSeen.computeIfAbsent(roomId, id -> new EnumMap<>(Color.class)).put(color, clock.instant());
    }

    public void forget(String roomId) {
        lastSeen.remove(roomId);
    }

    public Presence of(String roomId, Color color) {
        Instant latest = lastSeen.getOrDefault(roomId, Map.of()).get(color);
        if (latest == null) return isRecent(startedAt) ? Presence.UNKNOWN : Presence.DISCONNECTED;
        return isRecent(latest) ? Presence.CONNECTED : Presence.DISCONNECTED;
    }

    private boolean isRecent(Instant instant) {
        return clock.instant().isBefore(instant.plus(TIMEOUT));
    }
}
