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

public enum LoginVerdict {
    /**
     * Let the server handle the login.
     */
    ALLOW,
    /**
     * Never reply, as if nothing is there.
     */
    IGNORE,
    /**
     * The username is unknown: look it up with Mojang, then decide with {@link LoginFilter#decideAfterLookup}.
     */
    LOOKUP
}
