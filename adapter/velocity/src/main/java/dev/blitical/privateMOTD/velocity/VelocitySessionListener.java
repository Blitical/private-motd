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

import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.connection.DisconnectEvent;
import com.velocitypowered.api.event.connection.PostLoginEvent;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.ProxyServer;
import dev.blitical.privateMOTD.core.player.PlayerSessions;
import dev.blitical.privateMOTD.core.trust.ServerAccess;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * Forwards logins and disconnects to {@link PlayerSessions}.
 */
final class VelocitySessionListener {

    private final @NotNull ProxyServer proxy;
    private final @NotNull PlayerSessions sessions;
    private final @NotNull ServerAccess serverAccess;
    private final @NotNull ConcurrentMap<UUID, Player> online = new ConcurrentHashMap<>();

    VelocitySessionListener(@NotNull ProxyServer proxy, @NotNull PlayerSessions sessions,
            @NotNull ServerAccess serverAccess) {
        this.proxy = Objects.requireNonNull(proxy, "proxy");
        this.serverAccess = Objects.requireNonNull(serverAccess, "serverAccess");
        this.sessions = Objects.requireNonNull(sessions, "sessions");
    }

    @Subscribe(priority = Short.MIN_VALUE)
    public void onLogin(@NotNull PostLoginEvent event) {
        serverAccess.updateOnlinePlayers(proxy.getPlayerCount());
        startSession(event.getPlayer());
    }

    @Subscribe(priority = Short.MIN_VALUE)
    public void onDisconnect(@NotNull DisconnectEvent event) {
        serverAccess.updateOnlinePlayers(proxy.getPlayerCount());
        // A second login for an online player is refused, or replaces the first; neither ends the other's session.
        Player player = event.getPlayer();
        if (online.remove(player.getUniqueId(), player)) {
            sessions.quit(player.getUniqueId());
        }
    }

    void startSession(@NotNull Player player) {
        online.put(player.getUniqueId(), player);
        sessions.join(player.getUniqueId(), player.getUsername(), player.getRemoteAddress().getAddress(),
                player.hasPermission(PlayerSessions.TRUSTED_PERMISSION));
    }

    void refreshPermissions(@NotNull Iterable<Player> players) {
        for (Player player : players) {
            sessions.refreshPermission(player.getUniqueId(), player.hasPermission(PlayerSessions.TRUSTED_PERMISSION));
        }
    }
}
