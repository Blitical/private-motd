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

import dev.blitical.privateMOTD.core.trust.AccessLists;
import dev.blitical.privateMOTD.core.trust.ServerAccess;
import org.bukkit.OfflinePlayer;
import org.bukkit.Server;
import org.jetbrains.annotations.NotNull;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * Copies the whitelist, operators, bans and player count into {@link ServerAccess}. Must run on the server thread.
 */
final class AccessListRefresher implements Runnable {

    private final @NotNull Server server;
    private final @NotNull ServerAccess serverAccess;

    AccessListRefresher(@NotNull Server server, @NotNull ServerAccess serverAccess) {
        this.server = Objects.requireNonNull(server, "server");
        this.serverAccess = Objects.requireNonNull(serverAccess, "serverAccess");
    }

    @Override
    public void run() {
        Map<UUID, String> whitelisted = new HashMap<>();
        for (OfflinePlayer player : server.getWhitelistedPlayers()) {
            whitelisted.put(player.getUniqueId(), player.getName());
        }

        serverAccess.update(new AccessLists(server.hasWhitelist(), server.getOnlineMode(), whitelisted,
                ids(server.getOperators()), ids(server.getBannedPlayers()), server.getIPBans()));
        serverAccess.updateOnlinePlayers(server.getOnlinePlayers().size());
    }

    private static @NotNull Set<UUID> ids(@NotNull Set<OfflinePlayer> players) {
        Set<UUID> ids = new HashSet<>(players.size() * 2);
        for (OfflinePlayer player : players) {
            ids.add(player.getUniqueId());
        }
        return ids;
    }
}
