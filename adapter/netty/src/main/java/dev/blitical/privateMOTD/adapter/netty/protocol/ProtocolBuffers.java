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

import java.nio.charset.StandardCharsets;

/**
 * Reads and writes the Minecraft protocol's framing, VarInts and strings.
 */
public final class ProtocolBuffers {

    private static final int MAX_FRAME_LENGTH_BYTES = 3;
    private static final int MAX_VAR_INT_BYTES = 5;
    private static final int MAX_UTF8_BYTES_PER_CHAR = 3;

    private ProtocolBuffers() {
    }

    /**
     * Reads one length-prefixed frame. Leaves {@code in} untouched when the frame has not fully arrived yet.
     *
     * @return the frame's contents, or {@code null} when more bytes are needed
     */
    public static @Nullable ByteBuf readFrame(@NotNull ByteBuf in, int maxLength) throws MalformedPacketException {
        int start = in.readerIndex();
        int length = 0;
        for (int index = 0; index < MAX_FRAME_LENGTH_BYTES; index++) {
            if (!in.isReadable()) {
                in.readerIndex(start);
                return null;
            }

            byte part = in.readByte();
            length |= (part & 0x7F) << (7 * index);
            if ((part & 0x80) == 0) {
                if (length > maxLength) {
                    throw new MalformedPacketException("frame of " + length + " bytes is too long");
                }
                if (in.readableBytes() < length) {
                    in.readerIndex(start);
                    return null;
                }
                return in.readSlice(length);
            }
        }
        throw new MalformedPacketException("frame length is too long");
    }

    public static int readVarInt(@NotNull ByteBuf in) throws MalformedPacketException {
        int result = 0;
        for (int index = 0; index < MAX_VAR_INT_BYTES; index++) {
            if (!in.isReadable()) {
                throw new MalformedPacketException("VarInt ends early");
            }
            byte part = in.readByte();
            result |= (part & 0x7F) << (7 * index);
            if ((part & 0x80) == 0) {
                return result;
            }
        }
        throw new MalformedPacketException("VarInt is too long");
    }

    public static @NotNull String readString(@NotNull ByteBuf in, int maxChars) throws MalformedPacketException {
        int length = readVarInt(in);
        if (length < 0 || length > maxChars * MAX_UTF8_BYTES_PER_CHAR || length > in.readableBytes()) {
            throw new MalformedPacketException("string of " + length + " bytes does not fit");
        }

        String text = in.toString(in.readerIndex(), length, StandardCharsets.UTF_8);
        in.skipBytes(length);
        if (text.length() > maxChars) {
            throw new MalformedPacketException("string of " + text.length() + " characters is too long");
        }
        return text;
    }

    public static void writeVarInt(@NotNull ByteBuf out, int value) {
        int remaining = value;
        while ((remaining & ~0x7F) != 0) {
            out.writeByte((remaining & 0x7F) | 0x80);
            remaining >>>= 7;
        }
        out.writeByte(remaining);
    }

    public static int varIntSize(int value) {
        int size = 1;
        int remaining = value;
        while ((remaining & ~0x7F) != 0) {
            size++;
            remaining >>>= 7;
        }
        return size;
    }
}
