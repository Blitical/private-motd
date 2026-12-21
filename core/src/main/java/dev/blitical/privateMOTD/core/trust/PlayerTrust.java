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

package dev.blitical.privateMOTD.core.trust;

import org.jetbrains.annotations.NotNull;

import java.util.Objects;
import java.util.UUID;

public final class PlayerTrust {

    private final @NotNull UUID playerId;
    private final @NotNull String playerName;
    private final @NotNull PlayerTrustReason reason;

    public PlayerTrust(@NotNull UUID playerId, @NotNull String playerName, @NotNull PlayerTrustReason reason) {
        this.playerId = Objects.requireNonNull(playerId, "playerId");
        this.playerName = Objects.requireNonNull(playerName, "playerName");
        this.reason = Objects.requireNonNull(reason, "reason");
    }

    public boolean trusted() {
        return reason.trusted();
    }

    public @NotNull UUID playerId() {
        return playerId;
    }

    public @NotNull String playerName() {
        return playerName;
    }

    public @NotNull PlayerTrustReason reason() {
        return reason;
    }
}
