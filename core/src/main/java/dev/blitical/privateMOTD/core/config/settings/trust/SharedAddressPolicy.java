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

package dev.blitical.privateMOTD.core.config.settings.trust;

/**
 * How an address that several accounts have joined from is trusted through its players.
 */
public enum SharedAddressPolicy {
    ANY,
    ALL,
    NONE
}
