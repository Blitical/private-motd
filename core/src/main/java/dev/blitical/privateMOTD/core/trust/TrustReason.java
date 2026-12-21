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
 * Why a ping's address is or is not trusted, in the order the rules are checked.
 */
public enum TrustReason {
    DENIED_ADDRESS(false),
    BANNED_ADDRESS(false),
    TRUSTED_ADDRESS(true),
    TRUSTED_HOSTNAME(true),
    UNKNOWN_ADDRESS(false),
    SHARED_ADDRESS(false),
    TRUSTED_PLAYER(true),
    UNTRUSTED_PLAYER(false);

    private final boolean trusted;

    TrustReason(boolean trusted) {
        this.trusted = trusted;
    }

    public boolean trusted() {
        return trusted;
    }
}
