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

import dev.blitical.privateMOTD.core.config.profile.AudienceResponse;
import dev.blitical.privateMOTD.core.config.profile.PingMode;
import dev.blitical.privateMOTD.core.trust.TrustDecision;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;

/**
 * Who a ping comes from and which settings answer it. Made once per connection, so everything that handles the
 * connection later agrees on whether it is ignored.
 */
public final class PingDecision {

    private final @NotNull TrustDecision trust;
    private final @NotNull AudienceResponse audience;

    PingDecision(@NotNull TrustDecision trust, @NotNull AudienceResponse audience) {
        this.trust = Objects.requireNonNull(trust, "trust");
        this.audience = Objects.requireNonNull(audience, "audience");
    }

    /**
     * @return whether to leave the ping unanswered
     */
    public boolean ignored() {
        return audience.ping() == PingMode.IGNORE;
    }

    @NotNull TrustDecision trust() {
        return trust;
    }

    @NotNull AudienceResponse audience() {
        return audience;
    }
}
