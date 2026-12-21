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

import java.util.Objects;

/**
 * A connection about to ping: what the client said in its handshake, which server APIs before Paper 1.20.6 do not
 * expose, and how the ping is treated.
 */
public final class ConnectionInfo {

    private final @Nullable String hostname;
    private final int protocolVersion;
    private final @NotNull PingDecision decision;
    private @Nullable PingResponse response;

    /**
     * @param hostname the hostname normalized by {@link Hostnames#normalize}
     */
    public ConnectionInfo(@Nullable String hostname, int protocolVersion, @NotNull PingDecision decision) {
        this.hostname = hostname;
        this.protocolVersion = protocolVersion;
        this.decision = Objects.requireNonNull(decision, "decision");
    }

    public @Nullable String hostname() {
        return hostname;
    }

    public int protocolVersion() {
        return protocolVersion;
    }

    public @NotNull PingDecision decision() {
        return decision;
    }

    /**
     * @return the response the ping event was given, or {@code null} when no event has fired for this connection
     */
    public @Nullable PingResponse response() {
        return response;
    }

    /**
     * Keeps the response for the network layer. Only call it on the connection's network thread.
     */
    public void respondWith(@NotNull PingResponse response) {
        this.response = Objects.requireNonNull(response, "response");
    }
}
