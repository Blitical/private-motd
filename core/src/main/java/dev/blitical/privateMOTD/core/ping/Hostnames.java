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

import java.util.Locale;

public final class Hostnames {

    private Hostnames() {
    }

    /**
     * Normalizes the hostname a client sent in its handshake the way {@code trust.hostnames} is written: lowercase,
     * without the trailing dot or the data mod loaders append after a NUL character.
     *
     * @return the hostname, or {@code null} when the client sent none
     */
    public static @Nullable String normalize(@Nullable String raw) {
        if (raw == null) {
            return null;
        }

        String hostname = raw;
        int nul = hostname.indexOf('\0');
        if (nul >= 0) {
            hostname = hostname.substring(0, nul);
        }
        hostname = hostname.trim();
        if (hostname.endsWith(".")) {
            hostname = hostname.substring(0, hostname.length() - 1);
        }
        return hostname.isEmpty() ? null : hostname.toLowerCase(Locale.ROOT);
    }
}
