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
