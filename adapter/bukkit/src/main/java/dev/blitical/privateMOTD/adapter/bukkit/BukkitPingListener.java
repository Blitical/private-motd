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

package dev.blitical.privateMOTD.adapter.bukkit;

import dev.blitical.privateMOTD.core.PrivateMotdServices;
import dev.blitical.privateMOTD.core.ping.ConnectionContext;
import dev.blitical.privateMOTD.core.ping.ConnectionInfo;
import dev.blitical.privateMOTD.core.ping.PingPlanner;
import dev.blitical.privateMOTD.core.ping.PingRequest;
import dev.blitical.privateMOTD.core.ping.PingResponse;
import dev.blitical.privateMOTD.core.text.TextRenderer;
import net.kyori.adventure.text.Component;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.server.ServerListPingEvent;
import org.jetbrains.annotations.NotNull;

import java.util.Iterator;
import java.util.Objects;

/**
 * Sets the MOTD through {@link ServerListPingEvent}, which can otherwise only hide players. Ignoring pings, hover
 * lines and version text are left to the network layer.
 */
final class BukkitPingListener implements Listener {

    private final @NotNull PingPlanner planner;
    private final @NotNull TextRenderer renderer;
    private final @NotNull ConnectionContext connections;

    BukkitPingListener(@NotNull PrivateMotdServices services) {
        Objects.requireNonNull(services, "services");
        this.planner = services.pings();
        this.renderer = services.messages().renderer();
        this.connections = services.connections();
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPing(@NotNull ServerListPingEvent event) {
        ConnectionInfo info = connections.current();
        PingRequest request = info == null
                ? new PingRequest(event.getAddress(), null, PingRequest.UNKNOWN_PROTOCOL, event.getNumPlayers(),
                        event.getMaxPlayers())
                : new PingRequest(event.getAddress(), info, event.getNumPlayers(), event.getMaxPlayers());
        PingResponse response = planner.plan(request, false);
        if (info != null) {
            info.respondWith(response);
        }

        Component motd = response.motd();
        if (motd != null) {
            event.setMotd(renderer.legacy(motd, request.protocolVersion()));
        }
        if (response.playersHidden()) {
            removeAllPlayers(event);
        }
    }

    private static void removeAllPlayers(@NotNull ServerListPingEvent event) {
        try {
            Iterator<Player> players = event.iterator();
            while (players.hasNext()) {
                players.next();
                players.remove();
            }
        } catch (UnsupportedOperationException exception) {
            // Some forks fire the base event, which cannot remove players; the count then stays visible.
        }
    }
}
