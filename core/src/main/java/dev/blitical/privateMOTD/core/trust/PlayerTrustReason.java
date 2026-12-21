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

/**
 * Why a player is or is not trusted, in the order the rules are checked.
 */
public enum PlayerTrustReason {
    DENIED_BANNED(false, true),
    DENIED_MANUALLY(false, true),
    WHITELISTED(true, false),
    OPERATOR(true, false),
    PERMISSION(true, false),
    MANUALLY_TRUSTED(true, false),
    JOINED(true, false),
    NOT_ENOUGH_PLAYTIME(false, false),
    NO_RULE(false, false);

    private final boolean trusted;
    private final boolean denied;

    PlayerTrustReason(boolean trusted, boolean denied) {
        this.trusted = trusted;
        this.denied = denied;
    }

    public boolean trusted() {
        return trusted;
    }

    /**
     * @return whether a deny rule matched, which also keeps every address the player joined from untrusted
     */
    public boolean denied() {
        return denied;
    }
}
