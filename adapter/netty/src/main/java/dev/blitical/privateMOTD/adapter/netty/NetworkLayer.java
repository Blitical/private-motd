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

package dev.blitical.privateMOTD.adapter.netty;

import dev.blitical.privateMOTD.core.PrivateMotdServices;
import io.netty.channel.Channel;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Filters connections before the server sees them: ignored pings get no reply at all, so the server looks
 * switched off, and status responses can be edited where the server API falls short.
 */
public final class NetworkLayer {

    static final String ACCEPT_HANDLER = "privatemotd_accept";
    static final String CONNECTION_HANDLER = "privatemotd";

    private final @NotNull PrivateMotdServices services;
    private final @Nullable StatusRewriter statusRewriter;
    private final @NotNull IgnoredConnections ignoredConnections = new IgnoredConnections();
    private final @NotNull AcceptHandler acceptHandler = new AcceptHandler(this);
    private final @NotNull List<Channel> serverChannels = new CopyOnWriteArrayList<>();
    private volatile boolean active;

    /**
     * @param rewriteStatus whether to edit status responses, for servers whose ping API cannot set hover lines,
     *         version text or a hidden player count
     */
    public NetworkLayer(@NotNull PrivateMotdServices services, boolean rewriteStatus) {
        this.services = Objects.requireNonNull(services, "services");
        this.statusRewriter = rewriteStatus
                ? new StatusRewriter(services.pings(), services.messages().renderer())
                : null;
    }

    /**
     * Filters every listening channel that is not filtered yet, so it can be called again whenever the server starts
     * listening on another port.
     *
     * @param minecraftServer the server's internal server object, which owns its listening channels
     * @return whether the listening channels were found; they may not be bound yet early in startup
     */
    public synchronized boolean install(@NotNull Object minecraftServer) {
        Objects.requireNonNull(minecraftServer, "minecraftServer");
        List<Channel> channels = ServerChannels.find(minecraftServer);
        if (channels == null) {
            return false;
        }

        active = true;
        serverChannels.removeIf(channel -> !channel.isOpen());
        for (Channel channel : channels) {
            if (!serverChannels.contains(channel)) {
                channel.pipeline().addFirst(ACCEPT_HANDLER, acceptHandler);
                serverChannels.add(channel);
            }
        }
        return true;
    }

    /**
     * Stops filtering new connections. Connections already filtered let their traffic through from now on.
     */
    public synchronized void uninstall() {
        active = false;
        for (Channel channel : serverChannels) {
            try {
                channel.pipeline().remove(acceptHandler);
            } catch (NoSuchElementException exception) {
                // The channel was closed or the handler already removed.
            }
        }
        serverChannels.clear();
    }

    public boolean installed() {
        return !serverChannels.isEmpty();
    }

    boolean active() {
        return active;
    }

    @NotNull PrivateMotdServices services() {
        return services;
    }

    @Nullable StatusRewriter statusRewriter() {
        return statusRewriter;
    }

    @NotNull IgnoredConnections ignoredConnections() {
        return ignoredConnections;
    }
}
