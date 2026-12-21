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
import dev.blitical.privateMOTD.core.PrivateMotdServices;
import dev.blitical.privateMOTD.core.address.AddressExpiry;
import dev.blitical.privateMOTD.core.player.PlayerSessions;
import dev.blitical.privateMOTD.core.trust.AccessLists;
import org.jetbrains.annotations.NotNull;

import java.util.Collections;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * The repeating work on the proxy: keeping records and the access snapshot fresh.
 */
final class ProxyTasks {

    private static final long ACCESS_REFRESH_SECONDS = 5;
    private static final long PLAYTIME_FLUSH_MINUTES = 1;
    private static final long PERMISSION_REFRESH_MINUTES = 5;
    private static final long ADDRESS_EXPIRY_HOURS = 1;

    private ProxyTasks() {
    }

    static void start(@NotNull Object plugin, @NotNull ProxyServer proxy, @NotNull PrivateMotdServices services,
            @NotNull PlayerSessions sessions, @NotNull VelocitySessionListener listener) {
        Scheduler scheduler = proxy.getScheduler();
        // A proxy has no whitelist, operators or bans of its own, so only the player count is shared.
        scheduler.buildTask(plugin, () -> {
            services.serverAccess().update(proxyAccess(proxy));
            services.serverAccess().updateOnlinePlayers(proxy.getPlayerCount());
        })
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

    private static @NotNull AccessLists proxyAccess(@NotNull ProxyServer proxy) {
        return new AccessLists(false, proxy.getConfiguration().isOnlineMode(), Collections.<UUID, String>emptyMap(),
                Collections.<UUID>emptySet(), Collections.<UUID>emptySet(), Collections.<String>emptySet());
    }
}
