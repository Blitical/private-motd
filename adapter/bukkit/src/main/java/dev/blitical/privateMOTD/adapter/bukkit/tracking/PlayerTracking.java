package dev.blitical.privateMOTD.adapter.bukkit.tracking;

import dev.blitical.privateMOTD.core.PrivateMotdServices;
import dev.blitical.privateMOTD.core.address.AddressExpiry;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.bukkit.scheduler.BukkitScheduler;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;

/**
 * Keeps player records, known addresses and the server access snapshot up to date while the plugin runs.
 */
public final class PlayerTracking {

    private static final long ACCESS_REFRESH_TICKS = 5 * 20;
    private static final long PLAYTIME_FLUSH_TICKS = 60 * 20;
    private static final long PERMISSION_REFRESH_TICKS = 5 * 60 * 20;
    private static final long ADDRESS_EXPIRY_TICKS = 60 * 60 * 20;

    private final @NotNull PlayerSessionTracker sessions;

    private PlayerTracking(@NotNull PlayerSessionTracker sessions) {
        this.sessions = sessions;
    }

    public static @NotNull PlayerTracking start(@NotNull Plugin plugin, @NotNull PrivateMotdServices services) {
        Objects.requireNonNull(plugin, "plugin");
        Objects.requireNonNull(services, "services");

        BukkitScheduler scheduler = plugin.getServer().getScheduler();
        // The first refresh waits for the first tick: on 1.8.8, offline players cannot be created before a world
        // is loaded, and plugins enable at STARTUP before that.
        AccessListRefresher refresher = new AccessListRefresher(plugin.getServer(), services.serverAccess());
        scheduler.runTaskTimer(plugin, refresher, 0, ACCESS_REFRESH_TICKS);

        PlayerSessionTracker sessions = new PlayerSessionTracker(services.players(), services.knownAddresses(),
                System::currentTimeMillis);
        plugin.getServer().getPluginManager().registerEvents(sessions, plugin);
        for (Player player : plugin.getServer().getOnlinePlayers()) {
            sessions.startSession(player);
        }
        scheduler.runTaskTimer(plugin, sessions::flushPlaytime, PLAYTIME_FLUSH_TICKS, PLAYTIME_FLUSH_TICKS);
        scheduler.runTaskTimer(plugin, () -> sessions.refreshPermissions(plugin.getServer().getOnlinePlayers()),
                PERMISSION_REFRESH_TICKS, PERMISSION_REFRESH_TICKS);

        AddressExpiry expiry = new AddressExpiry(services.configuration(), services.knownAddresses(),
                System::currentTimeMillis);
        scheduler.runTaskTimerAsynchronously(plugin, expiry, PLAYTIME_FLUSH_TICKS, ADDRESS_EXPIRY_TICKS);
        return new PlayerTracking(sessions);
    }

    /**
     * Saves the playtime of everyone still online. Call it on the server thread before storage shuts down.
     */
    public void stop() {
        sessions.flushPlaytime();
    }
}
