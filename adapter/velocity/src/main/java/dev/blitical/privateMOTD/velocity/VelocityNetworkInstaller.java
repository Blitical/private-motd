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
import com.velocitypowered.api.event.proxy.ListenerBoundEvent;
import com.velocitypowered.api.network.ListenerType;
import com.velocitypowered.api.proxy.ProxyServer;
import dev.blitical.privateMOTD.adapter.netty.NetworkLayer;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Hooks into every port the proxy starts listening on, both at startup and when a reload changes the address.
 */
final class VelocityNetworkInstaller {

    private final @NotNull ProxyServer proxy;
    private final @NotNull NetworkLayer layer;
    private final @NotNull Logger logger;

    VelocityNetworkInstaller(@NotNull ProxyServer proxy, @NotNull NetworkLayer layer, @NotNull Logger logger) {
        this.proxy = Objects.requireNonNull(proxy, "proxy");
        this.layer = Objects.requireNonNull(layer, "layer");
        this.logger = Objects.requireNonNull(logger, "logger");
    }

    @Subscribe
    public void onListenerBound(@NotNull ListenerBoundEvent event) {
        if (event.getListenerType() != ListenerType.MINECRAFT) {
            return;
        }

        if (tryInstall()) {
            logger.info("Hooked into the proxy's network on " + event.getAddress() + ": ignored pings get no reply");
        } else {
            logger.warning("Could not hook into the proxy's network on " + event.getAddress()
                    + ", so pings set to IGNORE are closed instead of left unanswered");
        }
    }

    private boolean tryInstall() {
        try {
            return layer.install(proxy);
        } catch (RuntimeException exception) {
            logger.log(Level.FINE, "Could not reach the proxy's network", exception);
            return false;
        }
    }
}
