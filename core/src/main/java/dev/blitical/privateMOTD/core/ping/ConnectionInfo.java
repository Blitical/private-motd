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

import org.jetbrains.annotations.Nullable;

/**
 * What a client said in its handshake, which server APIs before Paper 1.20.6 do not expose.
 */
public final class ConnectionInfo {

    private final @Nullable String hostname;
    private final int protocolVersion;

    /**
     * @param hostname the hostname normalized by {@link Hostnames#normalize}
     */
    public ConnectionInfo(@Nullable String hostname, int protocolVersion) {
        this.hostname = hostname;
        this.protocolVersion = protocolVersion;
    }

    public @Nullable String hostname() {
        return hostname;
    }

    public int protocolVersion() {
        return protocolVersion;
    }
}
