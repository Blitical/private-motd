package dev.blitical.privateMOTD.core.condition;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.Objects;

/**
 * The moment and server state conditions are checked against. The local time is only worked out when a condition
 * asks for it, since most pings never need it.
 */
public final class ConditionContext {

    private final long nowMillis;
    private final @NotNull ZoneId zone;
    private final int onlinePlayers;
    private @Nullable ZonedDateTime localTime;

    public ConditionContext(long nowMillis, @NotNull ZoneId zone, int onlinePlayers) {
        this.nowMillis = nowMillis;
        this.zone = Objects.requireNonNull(zone, "zone");
        this.onlinePlayers = onlinePlayers;
    }

    public @NotNull ZonedDateTime localTime() {
        ZonedDateTime time = localTime;
        if (time == null) {
            time = Instant.ofEpochMilli(nowMillis).atZone(zone);
            localTime = time;
        }
        return time;
    }

    public int onlinePlayers() {
        return onlinePlayers;
    }
}
