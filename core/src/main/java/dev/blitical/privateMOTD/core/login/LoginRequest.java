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

package dev.blitical.privateMOTD.core.login;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.net.InetAddress;
import java.util.Objects;
import java.util.UUID;

/**
 * A login attempt as the client announced it, before the server has authenticated anything.
 */
public final class LoginRequest {

    private final @NotNull InetAddress address;
    private final @Nullable String hostname;
    private final @NotNull String name;
    private final @Nullable UUID playerId;

    /**
     * @param playerId the UUID the client claims, which 1.19.1+ clients send and older ones do not
     */
    public LoginRequest(@NotNull InetAddress address, @Nullable String hostname, @NotNull String name,
            @Nullable UUID playerId) {
        this.address = Objects.requireNonNull(address, "address");
        this.hostname = hostname;
        this.name = Objects.requireNonNull(name, "name");
        this.playerId = playerId;
    }

    public @NotNull InetAddress address() {
        return address;
    }

    public @Nullable String hostname() {
        return hostname;
    }

    public @NotNull String name() {
        return name;
    }

    public @Nullable UUID playerId() {
        return playerId;
    }
}
