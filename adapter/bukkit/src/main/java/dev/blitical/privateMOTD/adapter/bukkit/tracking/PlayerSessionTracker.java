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

package dev.blitical.privateMOTD.adapter.bukkit.tracking;

import dev.blitical.privateMOTD.core.player.PlayerSessions;
import dev.blitical.privateMOTD.core.trust.ServerAccess;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.jetbrains.annotations.NotNull;

import java.net.InetSocketAddress;
import java.util.Objects;

/**
 * Forwards joins and quits to {@link PlayerSessions}, and keeps the player count current between refreshes.
 */
final class PlayerSessionTracker implements Listener {

    private final @NotNull Server server;
    private final @NotNull PlayerSessions sessions;
    private final @NotNull ServerAccess serverAccess;

    PlayerSessionTracker(@NotNull Server server, @NotNull PlayerSessions sessions,
            @NotNull ServerAccess serverAccess) {
        this.server = Objects.requireNonNull(server, "server");
        this.sessions = Objects.requireNonNull(sessions, "sessions");
        this.serverAccess = Objects.requireNonNull(serverAccess, "serverAccess");
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onJoin(@NotNull PlayerJoinEvent event) {
        serverAccess.updateOnlinePlayers(server.getOnlinePlayers().size());
        startSession(event.getPlayer());
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onQuit(@NotNull PlayerQuitEvent event) {
        // The player who leaves is still listed as online during this event.
        serverAccess.updateOnlinePlayers(server.getOnlinePlayers().size() - 1);
        sessions.quit(event.getPlayer().getUniqueId());
    }

    void startSession(@NotNull Player player) {
        InetSocketAddress socketAddress = player.getAddress();
        sessions.join(player.getUniqueId(), player.getName(), socketAddress == null ? null : socketAddress.getAddress(),
                player.hasPermission(PlayerSessions.TRUSTED_PERMISSION));
    }

    void refreshPermissions(@NotNull Iterable<? extends Player> onlinePlayers) {
        for (Player player : onlinePlayers) {
            sessions.refreshPermission(player.getUniqueId(), player.hasPermission(PlayerSessions.TRUSTED_PERMISSION));
        }
    }
}
