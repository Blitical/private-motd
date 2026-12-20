package dev.blitical.privateMOTD.adapter.bukkit;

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
 * Answers pings through {@link ServerListPingEvent}, which can only change the MOTD and hide players. Ignoring
 * pings, hover lines and version text need the network layer.
 */
final class BukkitPingListener implements Listener {

    private final @NotNull PingPlanner planner;
    private final @NotNull TextRenderer renderer;

    BukkitPingListener(@NotNull PingPlanner planner, @NotNull TextRenderer renderer) {
        this.planner = Objects.requireNonNull(planner, "planner");
        this.renderer = Objects.requireNonNull(renderer, "renderer");
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onPing(@NotNull ServerListPingEvent event) {
        PingRequest request = new PingRequest(event.getAddress(), null, PingRequest.UNKNOWN_PROTOCOL,
                event.getNumPlayers(), event.getMaxPlayers());
        PingResponse response = planner.plan(request, false);

        Component motd = response.motd();
        if (motd != null) {
            event.setMotd(renderer.legacy(motd));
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
