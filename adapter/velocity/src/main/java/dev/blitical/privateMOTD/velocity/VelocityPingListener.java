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

import com.velocitypowered.api.event.ResultedEvent;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.proxy.ProxyPingEvent;
import com.velocitypowered.api.proxy.InboundConnection;
import com.velocitypowered.api.proxy.server.ServerPing;
import dev.blitical.privateMOTD.core.ping.Hostnames;
import dev.blitical.privateMOTD.core.ping.PingPlanner;
import dev.blitical.privateMOTD.core.ping.PingRequest;
import dev.blitical.privateMOTD.core.ping.PingResponse;
import dev.blitical.privateMOTD.core.text.TextRenderer;
import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.net.InetSocketAddress;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Applies the planned response through {@link ProxyPingEvent}, which can change every part of it. Denied pings
 * are closed without a reply; the network layer usually drops them before they get here.
 */
final class VelocityPingListener {

    private static final UUID HOVER_LINE_ID = new UUID(0, 0);
    private static final int INCOMPATIBLE_PROTOCOL = -1;
    private static final int FIRST_HEX_COLOR_PROTOCOL = 735;
    // After other plugins have set their MOTD, so a hidden ping cannot be filled in again by them.
    private static final short LATE_PRIORITY = Short.MIN_VALUE / 2;

    private final @NotNull PingPlanner planner;
    private final @NotNull TextRenderer renderer;

    VelocityPingListener(@NotNull PingPlanner planner, @NotNull TextRenderer renderer) {
        this.planner = Objects.requireNonNull(planner, "planner");
        this.renderer = Objects.requireNonNull(renderer, "renderer");
    }

    @Subscribe(priority = LATE_PRIORITY)
    public void onPing(@NotNull ProxyPingEvent event) {
        InboundConnection connection = event.getConnection();
        ServerPing ping = event.getPing();
        int protocol = connection.getProtocolVersion().getProtocol();
        PingRequest request = new PingRequest(connection.getRemoteAddress().getAddress(), hostname(connection),
                protocol, ping.getPlayers().map(ServerPing.Players::getOnline).orElse(0),
                ping.getPlayers().map(ServerPing.Players::getMax).orElse(0));
        PingResponse response = planner.plan(request, true);
        if (response.ignored()) {
            event.setResult(ResultedEvent.GenericResult.denied());
            return;
        }

        boolean hexColors = protocol >= FIRST_HEX_COLOR_PROTOCOL;
        ServerPing.Builder builder = ping.asBuilder();
        Component motd = response.motd();
        if (motd != null) {
            builder.description(motd);
        }
        if (response.playersHidden()) {
            builder.nullPlayers();
        }

        List<Component> hover = response.hover();
        if (hover != null) {
            builder.clearSamplePlayers();
            for (Component line : hover) {
                builder.samplePlayers(new ServerPing.SamplePlayer(renderer.legacy(line, hexColors), HOVER_LINE_ID));
            }
        }

        Component version = response.version();
        if (version != null) {
            builder.version(new ServerPing.Version(INCOMPATIBLE_PROTOCOL, renderer.legacy(version, hexColors)));
        }
        event.setPing(builder.build());
    }

    private static @Nullable String hostname(@NotNull InboundConnection connection) {
        InetSocketAddress virtualHost = connection.getVirtualHost().orElse(null);
        return virtualHost == null ? null : Hostnames.normalize(virtualHost.getHostString());
    }
}
