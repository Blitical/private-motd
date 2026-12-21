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

import dev.blitical.privateMOTD.adapter.PingAdapter;
import dev.blitical.privateMOTD.adapter.bukkit.network.NetworkInstaller;
import dev.blitical.privateMOTD.adapter.netty.NetworkLayer;
import dev.blitical.privateMOTD.core.PrivateMotdServices;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Paper 1.20.6 and newer, compiled for Java 21. The ping API sets everything in the status response; the network
 * layer leaves ignored pings without any reply, where cancelling the ping event would close the connection.
 */
public final class PaperPingAdapter implements PingAdapter {

    private @Nullable NetworkLayer network;

    @Override
    public @NotNull String name() {
        return "Paper";
    }

    @Override
    public void enable(@NotNull Plugin plugin, @NotNull PrivateMotdServices services) {
        PaperPingListener listener = new PaperPingListener(services.pings(), services.messages().renderer());
        plugin.getServer().getPluginManager().registerEvents(listener, plugin);

        NetworkLayer layer = new NetworkLayer(services, false);
        network = layer;
        NetworkInstaller.install(plugin, layer);
    }

    @Override
    public void disable() {
        NetworkLayer layer = network;
        if (layer != null) {
            layer.uninstall();
        }
    }
}
