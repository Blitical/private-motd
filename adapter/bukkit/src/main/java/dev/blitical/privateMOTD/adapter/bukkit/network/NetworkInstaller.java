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

package dev.blitical.privateMOTD.adapter.bukkit.network;

import dev.blitical.privateMOTD.adapter.netty.NetworkLayer;
import org.bukkit.Server;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;
import java.util.logging.Level;

/**
 * Puts the {@link NetworkLayer} on the server's listening channels, retrying on the first tick when the server
 * has not bound its port yet.
 */
public final class NetworkInstaller {

    private NetworkInstaller() {
    }

    public static void install(@NotNull Plugin plugin, @NotNull NetworkLayer layer) {
        Objects.requireNonNull(plugin, "plugin");
        Objects.requireNonNull(layer, "layer");

        if (tryInstall(plugin, layer)) {
            return;
        }
        plugin.getServer().getScheduler().runTask(plugin, () -> {
            if (!tryInstall(plugin, layer)) {
                plugin.getLogger().warning("Could not hook into the server's network, so pings set to IGNORE are "
                        + "answered and only the MOTD and player count can be changed");
            }
        });
    }

    private static boolean tryInstall(@NotNull Plugin plugin, @NotNull NetworkLayer layer) {
        Server server = plugin.getServer();
        try {
            Object minecraftServer = server.getClass().getMethod("getServer").invoke(server);
            if (minecraftServer != null && layer.install(minecraftServer)) {
                plugin.getLogger().info("Hooked into the server's network: ignored pings get no reply");
                return true;
            }
        } catch (ReflectiveOperationException | RuntimeException exception) {
            plugin.getLogger().log(Level.FINE, "Could not reach the server's network", exception);
        }
        return false;
    }
}
