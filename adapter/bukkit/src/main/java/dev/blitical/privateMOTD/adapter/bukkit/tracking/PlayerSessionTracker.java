package dev.blitical.privateMOTD.adapter.bukkit.tracking;

import dev.blitical.privateMOTD.core.address.KnownAddressRegistry;
import dev.blitical.privateMOTD.core.player.PlayerDirectory;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.jetbrains.annotations.NotNull;

import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.function.LongSupplier;

/**
 * Records joins, the addresses players join from and their playtime. Every method runs on the server thread.
 */
final class PlayerSessionTracker implements Listener {

    static final String TRUSTED_PERMISSION = "privatemotd.trusted";

    private final @NotNull PlayerDirectory players;
    private final @NotNull KnownAddressRegistry addresses;
    private final @NotNull LongSupplier clock;
    private final @NotNull Map<UUID, Long> sessionStarts = new HashMap<>();

    PlayerSessionTracker(@NotNull PlayerDirectory players, @NotNull KnownAddressRegistry addresses,
            @NotNull LongSupplier clock) {
        this.players = Objects.requireNonNull(players, "players");
        this.addresses = Objects.requireNonNull(addresses, "addresses");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(@NotNull PlayerJoinEvent event) {
        startSession(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(@NotNull PlayerQuitEvent event) {
        UUID id = event.getPlayer().getUniqueId();
        Long start = sessionStarts.remove(id);
        if (start != null) {
            players.addPlaytime(id, elapsedSeconds(start, clock.getAsLong()));
        }
    }

    void startSession(@NotNull Player player) {
        long now = clock.getAsLong();
        UUID id = player.getUniqueId();
        players.recordJoin(id, player.getName(), now, player.hasPermission(TRUSTED_PERMISSION));
        sessionStarts.put(id, now);

        InetSocketAddress socketAddress = player.getAddress();
        InetAddress address = socketAddress == null ? null : socketAddress.getAddress();
        if (address != null) {
            addresses.remember(address, id, now);
        }
    }

    /**
     * Saves the playtime of everyone online so far, so a crash loses at most one interval.
     */
    void flushPlaytime() {
        long now = clock.getAsLong();
        for (Map.Entry<UUID, Long> session : sessionStarts.entrySet()) {
            long seconds = elapsedSeconds(session.getValue(), now);
            if (seconds > 0) {
                players.addPlaytime(session.getKey(), seconds);
                session.setValue(session.getValue() + TimeUnit.SECONDS.toMillis(seconds));
            }
        }
    }

    void refreshPermissions(@NotNull Iterable<? extends Player> onlinePlayers) {
        for (Player player : onlinePlayers) {
            players.setPermissionTrusted(player.getUniqueId(), player.hasPermission(TRUSTED_PERMISSION));
        }
    }

    private static long elapsedSeconds(long startMillis, long nowMillis) {
        return TimeUnit.MILLISECONDS.toSeconds(Math.max(0, nowMillis - startMillis));
    }
}
