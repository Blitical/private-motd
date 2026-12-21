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

import io.netty.buffer.ByteBuf;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;

/**
 * The first packet of every modern connection: which protocol the client speaks, the address it typed and whether
 * it wants the server status or to log in.
 */
public final class Handshake {

    public static final int STATUS = 1;
    public static final int LOGIN = 2;
    public static final int TRANSFER = 3;

    private static final int PACKET_ID = 0x00;
    // Proxies forward player data inside the hostname, so it can be far longer than the 255 characters of vanilla.
    private static final int MAX_HOSTNAME_CHARS = 32767;
    private static final int MAX_FRAME_LENGTH = 1 + 5 + 3 + MAX_HOSTNAME_CHARS * 3 + 2 + 5;

    private final int protocolVersion;
    private final @NotNull String hostname;
    private final int nextState;
    private final int length;

    private Handshake(int protocolVersion, @NotNull String hostname, int nextState, int length) {
        this.protocolVersion = protocolVersion;
        this.hostname = Objects.requireNonNull(hostname, "hostname");
        this.nextState = nextState;
        this.length = length;
    }

    /**
     * Reads the handshake at the start of {@code buffer} without consuming it.
     *
     * @return the handshake, or {@code null} when it has not fully arrived yet
     */
    public static @Nullable Handshake peek(@NotNull ByteBuf buffer) throws MalformedPacketException {
        ByteBuf in = buffer.duplicate();
        ByteBuf frame = ProtocolBuffers.readFrame(in, MAX_FRAME_LENGTH);
        if (frame == null) {
            return null;
        }

        if (ProtocolBuffers.readVarInt(frame) != PACKET_ID) {
            throw new MalformedPacketException("first packet is not a handshake");
        }
        int protocolVersion = ProtocolBuffers.readVarInt(frame);
        String hostname = ProtocolBuffers.readString(frame, MAX_HOSTNAME_CHARS);
        if (frame.readableBytes() < 2) {
            throw new MalformedPacketException("handshake ends before the port");
        }
        frame.skipBytes(2);
        int nextState = ProtocolBuffers.readVarInt(frame);
        return new Handshake(protocolVersion, hostname, nextState, in.readerIndex() - buffer.readerIndex());
    }

    public int protocolVersion() {
        return protocolVersion;
    }

    /**
     * @return the hostname exactly as sent, including any data mod loaders or proxies append
     */
    public @NotNull String hostname() {
        return hostname;
    }

    public int nextState() {
        return nextState;
    }

    /**
     * @return how many bytes the handshake takes up, including its length prefix
     */
    public int length() {
        return length;
    }
}
