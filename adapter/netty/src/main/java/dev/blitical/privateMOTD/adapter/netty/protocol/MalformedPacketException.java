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

package dev.blitical.privateMOTD.adapter.netty.protocol;

import org.jetbrains.annotations.NotNull;

/**
 * The bytes are not a Minecraft packet. Thrown without a stack trace: scanners send garbage all the time.
 */
public final class MalformedPacketException extends Exception {

    private static final long serialVersionUID = 1L;

    public MalformedPacketException(@NotNull String message) {
        super(message, null, false, false);
    }
}
