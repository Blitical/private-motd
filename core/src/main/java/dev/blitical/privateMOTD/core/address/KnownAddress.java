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

package dev.blitical.privateMOTD.core.address;

import org.jetbrains.annotations.NotNull;

import java.util.Objects;
import java.util.UUID;

/**
 * An IP address a player has joined from, which is therefore allowed to see the MOTD.
 */
public final class KnownAddress {

    private final @NotNull String address;
    private final @NotNull UUID playerId;
    private final long lastSeenMillis;

    public KnownAddress(@NotNull String address, @NotNull UUID playerId, long lastSeenMillis) {
        this.address = Objects.requireNonNull(address, "address");
        this.playerId = Objects.requireNonNull(playerId, "playerId");
        this.lastSeenMillis = lastSeenMillis;
    }

    public @NotNull String address() {
        return address;
    }

    public @NotNull UUID playerId() {
        return playerId;
    }

    public long lastSeenMillis() {
        return lastSeenMillis;
    }

    @Override
    public boolean equals(Object other) {
        if (!(other instanceof KnownAddress)) {
            return false;
        }

        KnownAddress that = (KnownAddress) other;
        return lastSeenMillis == that.lastSeenMillis && address.equals(that.address) && playerId.equals(that.playerId);
    }

    @Override
    public int hashCode() {
        return Objects.hash(address, playerId, lastSeenMillis);
    }
}
