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

package dev.blitical.privateMOTD.core.ping;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.net.InetAddress;
import java.util.Objects;

/**
 * A status ping as the server is about to answer it.
 */
public final class PingRequest {

    public static final int UNKNOWN_PROTOCOL = -1;

    private final @NotNull InetAddress address;
    private final @Nullable String hostname;
    private final int protocolVersion;
    private final int onlinePlayers;
    private final int maxPlayers;
    private final @Nullable PingDecision decision;

    /**
     * @param hostname the hostname from the handshake, normalized by {@link Hostnames#normalize}
     */
    public PingRequest(@NotNull InetAddress address, @Nullable String hostname, int protocolVersion,
            int onlinePlayers, int maxPlayers) {
        this(address, hostname, protocolVersion, onlinePlayers, maxPlayers, null);
    }

    public PingRequest(@NotNull InetAddress address, @NotNull ConnectionInfo connection, int onlinePlayers,
            int maxPlayers) {
        this(address, connection.hostname(), connection.protocolVersion(), onlinePlayers, maxPlayers,
                connection.decision());
    }

    private PingRequest(@NotNull InetAddress address, @Nullable String hostname, int protocolVersion,
            int onlinePlayers, int maxPlayers, @Nullable PingDecision decision) {
        this.address = Objects.requireNonNull(address, "address");
        this.hostname = hostname;
        this.protocolVersion = protocolVersion;
        this.onlinePlayers = onlinePlayers;
        this.maxPlayers = maxPlayers;
        this.decision = decision;
    }

    public @NotNull InetAddress address() {
        return address;
    }

    public @Nullable String hostname() {
        return hostname;
    }

    /**
     * @return the client's protocol version, or {@link #UNKNOWN_PROTOCOL}
     */
    public int protocolVersion() {
        return protocolVersion;
    }

    public int onlinePlayers() {
        return onlinePlayers;
    }

    public int maxPlayers() {
        return maxPlayers;
    }

    /**
     * @return what was decided when the client connected, or {@code null} when the network layer did not see it
     */
    @Nullable PingDecision decision() {
        return decision;
    }
}
