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

import com.google.inject.Inject;
import com.velocitypowered.api.command.CommandMeta;
import com.velocitypowered.api.event.Subscribe;
import com.velocitypowered.api.event.proxy.ProxyInitializeEvent;
import com.velocitypowered.api.event.proxy.ProxyShutdownEvent;
import com.velocitypowered.api.plugin.annotation.DataDirectory;
import com.velocitypowered.api.proxy.Player;
import com.velocitypowered.api.proxy.ProxyServer;
import dev.blitical.privateMOTD.adapter.netty.NetworkLayer;
import dev.blitical.privateMOTD.core.PrivateMotdRuntime;
import dev.blitical.privateMOTD.core.PrivateMotdServices;
import dev.blitical.privateMOTD.core.command.CommandRegistry;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.nio.file.Path;
import java.util.Objects;
import java.util.logging.Logger;

public final class PrivateMOTDVelocity {

    private final @NotNull ProxyServer proxy;
    private final @NotNull Logger logger;
    private final @NotNull Path dataDirectory;
    private @Nullable PrivateMotdRuntime runtime;
    private @Nullable NetworkLayer network;

    @Inject
    public PrivateMOTDVelocity(@NotNull ProxyServer proxy, @NotNull org.slf4j.Logger logger,
            @DataDirectory @NotNull Path dataDirectory) {
        this.proxy = Objects.requireNonNull(proxy, "proxy");
        // Velocity routes java.util.logging to its console, and a logger of the same name keeps the plugin tag.
        this.logger = Logger.getLogger(Objects.requireNonNull(logger, "logger").getName());
        this.dataDirectory = Objects.requireNonNull(dataDirectory, "dataDirectory");
    }

    @Subscribe
    public void onInitialize(@NotNull ProxyInitializeEvent event) {
        String version = proxy.getPluginManager().fromInstance(this)
                .flatMap(container -> container.getDescription().getVersion())
                .orElse("unknown");
        PrivateMotdRuntime started = PrivateMotdRuntime.start(dataDirectory, new VelocityYamlReader(), logger,
                version, false, true);
        runtime = started;
        PrivateMotdServices services = started.services();

        proxy.getEventManager().register(this, new VelocityPingListener(services.pings(),
                services.messages().renderer()));
        VelocitySessionListener sessions = new VelocitySessionListener(proxy, started.sessions(),
                services.serverAccess());
        proxy.getEventManager().register(this, sessions);
        for (Player player : proxy.getAllPlayers()) {
            sessions.startSession(player);
        }
        ProxyTasks.start(this, proxy, services, started.sessions(), sessions);

        String platform = "Velocity " + proxy.getVersion().getVersion();
        CommandMeta meta = proxy.getCommandManager().metaBuilder("privatemotd").aliases("pmotd").plugin(this).build();
        proxy.getCommandManager().register(meta, new VelocityCommand(CommandRegistry.create(services, version,
                platform)));

        NetworkLayer layer = new NetworkLayer(services, false);
        network = layer;
        proxy.getEventManager().register(this, new VelocityNetworkInstaller(proxy, layer, logger));

        logger.info("Running on " + platform + " with the \"" + services.configuration().activeProfile().name()
                + "\" profile");
    }

    @Subscribe
    public void onShutdown(@NotNull ProxyShutdownEvent event) {
        NetworkLayer currentNetwork = network;
        if (currentNetwork != null) {
            currentNetwork.uninstall();
        }
        PrivateMotdRuntime currentRuntime = runtime;
        if (currentRuntime != null) {
            currentRuntime.close();
        }
    }
}
