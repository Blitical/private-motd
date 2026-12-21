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

package dev.blitical.privateMOTD.adapter.paper;

import com.destroystokyo.paper.event.server.PaperServerListPingEvent;
import com.destroystokyo.paper.event.server.PaperServerListPingEvent.ListedPlayerInfo;
import com.destroystokyo.paper.network.StatusClient;
import dev.blitical.privateMOTD.core.PrivateMotdServices;
import dev.blitical.privateMOTD.core.ping.ConnectionContext;
import dev.blitical.privateMOTD.core.ping.ConnectionInfo;
import dev.blitical.privateMOTD.core.ping.Hostnames;
import dev.blitical.privateMOTD.core.ping.PingPlanner;
import dev.blitical.privateMOTD.core.ping.PingRequest;
import dev.blitical.privateMOTD.core.ping.PingResponse;
import dev.blitical.privateMOTD.core.text.TextRenderer;
import net.kyori.adventure.text.Component;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.net.InetSocketAddress;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Answers pings through {@link PaperServerListPingEvent}. Only String APIs are used: Adventure is relocated in this
 * plugin, so its types differ from the ones in Paper's API.
 */
final class PaperPingListener implements Listener {

    private static final UUID HOVER_LINE_ID = new UUID(0, 0);
    private static final int INCOMPATIBLE_PROTOCOL = -1;

    private final @NotNull PingPlanner planner;
    private final @NotNull TextRenderer renderer;
    private final @NotNull ConnectionContext connections;

    PaperPingListener(@NotNull PrivateMotdServices services) {
        Objects.requireNonNull(services, "services");
        this.planner = services.pings();
        this.renderer = services.messages().renderer();
        this.connections = services.connections();
    }

    // setMotd(String) is deprecated for motd(Component), which takes Paper's Adventure types rather than ours.
    @SuppressWarnings("deprecation")
    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPing(@NotNull PaperServerListPingEvent event) {
        PingRequest request = request(event);
        PingResponse response = planner.plan(request, true);
        if (response.ignored()) {
            event.setCancelled(true);
            return;
        }

        int protocol = request.protocolVersion();
        Component motd = response.motd();
        if (motd != null) {
            event.setMotd(renderer.legacy(motd, protocol));
        }
        if (response.playersHidden()) {
            event.setHidePlayers(true);
        }

        List<Component> hover = response.hover();
        if (hover != null) {
            List<ListedPlayerInfo> listedPlayers = event.getListedPlayers();
            listedPlayers.clear();
            for (Component line : hover) {
                listedPlayers.add(new ListedPlayerInfo(renderer.legacy(line, protocol), HOVER_LINE_ID));
            }
        }

        Component version = response.version();
        if (version != null) {
            event.setVersion(renderer.legacy(version, protocol));
            event.setProtocolVersion(INCOMPATIBLE_PROTOCOL);
        }
    }

    private @NotNull PingRequest request(@NotNull PaperServerListPingEvent event) {
        ConnectionInfo info = connections.current();
        if (info != null) {
            return new PingRequest(event.getAddress(), info, event.getNumPlayers(), event.getMaxPlayers());
        }
        StatusClient client = event.getClient();
        return new PingRequest(event.getAddress(), hostname(client), client.getProtocolVersion(),
                event.getNumPlayers(), event.getMaxPlayers());
    }

    private static @Nullable String hostname(@NotNull StatusClient client) {
        InetSocketAddress virtualHost = client.getVirtualHost();
        return virtualHost == null ? null : Hostnames.normalize(virtualHost.getHostString());
    }
}
