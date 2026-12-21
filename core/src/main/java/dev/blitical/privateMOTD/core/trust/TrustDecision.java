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
import org.jetbrains.annotations.Nullable;

import java.util.Objects;

/**
 * Whether a ping is trusted, and why: the matching rule's value, and the deciding player when players decided.
 */
public final class TrustDecision {

    private final @NotNull TrustReason reason;
    private final @NotNull String detail;
    private final @Nullable PlayerTrust player;

    private TrustDecision(@NotNull TrustReason reason, @NotNull String detail, @Nullable PlayerTrust player) {
        this.reason = reason;
        this.detail = detail;
        this.player = player;
    }

    static @NotNull TrustDecision of(@NotNull TrustReason reason, @NotNull String detail) {
        return new TrustDecision(Objects.requireNonNull(reason, "reason"), Objects.requireNonNull(detail, "detail"),
                null);
    }

    static @NotNull TrustDecision byPlayer(@NotNull PlayerTrust player) {
        TrustReason reason = player.trusted() ? TrustReason.TRUSTED_PLAYER : TrustReason.UNTRUSTED_PLAYER;
        return new TrustDecision(reason, player.playerName(), player);
    }

    public boolean trusted() {
        return reason.trusted();
    }

    public @NotNull TrustReason reason() {
        return reason;
    }

    /**
     * @return the address range, hostname, player name or account count the decision was based on
     */
    public @NotNull String detail() {
        return detail;
    }

    public @Nullable PlayerTrust player() {
        return player;
    }
}
