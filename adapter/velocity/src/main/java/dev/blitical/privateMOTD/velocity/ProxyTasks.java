/*
 * Copyright (c) 2026 Blitical
 * Licensed under the MIT License
 *
 * This file is part of PrivateMOTD:
 * https://github.com/Blitical/private-motd
 *
 * License details can be found at:
 * https://github.com/Blitical/private-motd/blob/HEAD/LICENSE
 */

package dev.blitical.privateMOTD.velocity;

import com.velocitypowered.api.proxy.ProxyServer;
import com.velocitypowered.api.scheduler.Scheduler;
import dev.blitical.privateMOTD.adapter.netty.NetworkLayer;
import dev.blitical.privateMOTD.core.PrivateMotdServices;
import dev.blitical.privateMOTD.core.address.AddressExpiry;
import dev.blitical.privateMOTD.core.player.PlayerSessions;
import dev.blitical.privateMOTD.core.trust.AccessLists;
import org.jetbrains.annotations.NotNull;

import java.util.Collections;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * The repeating work on the proxy: keeping records and the access snapshot fresh, and hooking into the network
 * once the proxy has bound its ports.
 */
final class ProxyTasks {

    private static final long ACCESS_REFRESH_SECONDS = 5;
    private static final long PLAYTIME_FLUSH_MINUTES = 1;
    private static final long PERMISSION_REFRESH_MINUTES = 5;
    private static final long ADDRESS_EXPIRY_HOURS = 1;
    private static final int NETWORK_ATTEMPTS = 30;

    private ProxyTasks() {
    }

    static void start(@NotNull Object plugin, @NotNull ProxyServer proxy, @NotNull PrivateMotdServices services,
            @NotNull PlayerSessions sessions, @NotNull VelocitySessionListener listener) {
        Scheduler scheduler = proxy.getScheduler();
        // A proxy has no whitelist, operators or bans of its own, so only the player count is shared.
        scheduler.buildTask(plugin, () -> services.serverAccess().update(proxyAccess(proxy)))
                .repeat(ACCESS_REFRESH_SECONDS, TimeUnit.SECONDS)
                .schedule();
        scheduler.buildTask(plugin, sessions::flushPlaytime)
                .delay(PLAYTIME_FLUSH_MINUTES, TimeUnit.MINUTES)
                .repeat(PLAYTIME_FLUSH_MINUTES, TimeUnit.MINUTES)
                .schedule();
        scheduler.buildTask(plugin, () -> listener.refreshPermissions(proxy.getAllPlayers()))
                .delay(PERMISSION_REFRESH_MINUTES, TimeUnit.MINUTES)
                .repeat(PERMISSION_REFRESH_MINUTES, TimeUnit.MINUTES)
                .schedule();

        AddressExpiry expiry = new AddressExpiry(services.configuration(), services.knownAddresses(),
                System::currentTimeMillis);
        scheduler.buildTask(plugin, expiry)
                .delay(PLAYTIME_FLUSH_MINUTES, TimeUnit.MINUTES)
                .repeat(ADDRESS_EXPIRY_HOURS, TimeUnit.HOURS)
                .schedule();
    }

    /**
     * Velocity binds its ports after plugins initialize, so this retries every second until they are bound.
     */
    static void installNetwork(@NotNull Object plugin, @NotNull ProxyServer proxy, @NotNull NetworkLayer layer,
            @NotNull Logger logger) {
        AtomicInteger attempts = new AtomicInteger();
        proxy.getScheduler().buildTask(plugin, task -> {
            if (tryInstall(proxy, layer, logger)) {
                logger.info("Hooked into the proxy's network: ignored pings get no reply");
                task.cancel();
            } else if (attempts.incrementAndGet() >= NETWORK_ATTEMPTS) {
                logger.warning("Could not hook into the proxy's network, so pings set to IGNORE are closed "
                        + "instead of left unanswered");
                task.cancel();
            }
        }).repeat(1, TimeUnit.SECONDS).schedule();
    }

    private static boolean tryInstall(@NotNull ProxyServer proxy, @NotNull NetworkLayer layer,
            @NotNull Logger logger) {
        try {
            return layer.install(proxy);
        } catch (RuntimeException exception) {
            logger.log(Level.FINE, "Could not reach the proxy's network", exception);
            return false;
        }
    }

    private static @NotNull AccessLists proxyAccess(@NotNull ProxyServer proxy) {
        return new AccessLists(false, proxy.getConfiguration().isOnlineMode(), Collections.<UUID, String>emptyMap(),
                Collections.<UUID>emptySet(), Collections.<UUID>emptySet(), Collections.<String>emptySet(),
                proxy.getPlayerCount());
    }
}
