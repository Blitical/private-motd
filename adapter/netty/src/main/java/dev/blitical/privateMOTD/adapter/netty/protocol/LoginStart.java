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
import java.util.UUID;

/**
 * The packet that starts a login: the username, and from 1.19.1 the UUID the client claims.
 */
public final class LoginStart {

    private static final int PACKET_ID = 0x00;
    private static final int MAX_NAME_CHARS = 16;
    private static final int MAX_FRAME_LENGTH = 4096;
    private static final int SIGNATURE_DATA_PROTOCOL = 759;
    private static final int OPTIONAL_UUID_PROTOCOL = 760;
    private static final int UNSIGNED_OPTIONAL_UUID_PROTOCOL = 761;
    private static final int REQUIRED_UUID_PROTOCOL = 764;

    private final @NotNull String name;
    private final @Nullable UUID playerId;

    private LoginStart(@NotNull String name, @Nullable UUID playerId) {
        this.name = Objects.requireNonNull(name, "name");
        this.playerId = playerId;
    }

    /**
     * Reads the Login Start packet that follows the handshake, without consuming anything.
     *
     * @param offset where the packet starts, relative to the buffer's reader index
     * @return the packet, or {@code null} when it has not fully arrived yet
     */
    public static @Nullable LoginStart peek(@NotNull ByteBuf buffer, int offset, int protocolVersion)
            throws MalformedPacketException {
        ByteBuf in = buffer.duplicate();
        in.skipBytes(offset);
        ByteBuf frame = ProtocolBuffers.readFrame(in, MAX_FRAME_LENGTH);
        if (frame == null) {
            return null;
        }

        if (ProtocolBuffers.readVarInt(frame) != PACKET_ID) {
            throw new MalformedPacketException("second packet is not a login start");
        }
        String name = ProtocolBuffers.readString(frame, MAX_NAME_CHARS);
        return new LoginStart(name, readPlayerId(frame, protocolVersion));
    }

    public @NotNull String name() {
        return name;
    }

    public @Nullable UUID playerId() {
        return playerId;
    }

    private static @Nullable UUID readPlayerId(@NotNull ByteBuf frame, int protocolVersion)
            throws MalformedPacketException {
        if (protocolVersion >= REQUIRED_UUID_PROTOCOL) {
            return readUuid(frame);
        }
        if (protocolVersion < SIGNATURE_DATA_PROTOCOL) {
            return null;
        }
        if (protocolVersion < UNSIGNED_OPTIONAL_UUID_PROTOCOL && readBoolean(frame)) {
            skipSignatureData(frame);
        }
        if (protocolVersion >= OPTIONAL_UUID_PROTOCOL && readBoolean(frame)) {
            return readUuid(frame);
        }
        return null;
    }

    private static void skipSignatureData(@NotNull ByteBuf frame) throws MalformedPacketException {
        skip(frame, Long.BYTES);
        skip(frame, ProtocolBuffers.readVarInt(frame));
        skip(frame, ProtocolBuffers.readVarInt(frame));
    }

    private static boolean readBoolean(@NotNull ByteBuf frame) throws MalformedPacketException {
        if (!frame.isReadable()) {
            throw new MalformedPacketException("login start ends early");
        }
        return frame.readBoolean();
    }

    private static @NotNull UUID readUuid(@NotNull ByteBuf frame) throws MalformedPacketException {
        if (frame.readableBytes() < 2 * Long.BYTES) {
            throw new MalformedPacketException("login start ends before the UUID");
        }
        return new UUID(frame.readLong(), frame.readLong());
    }

    private static void skip(@NotNull ByteBuf frame, int bytes) throws MalformedPacketException {
        if (bytes < 0 || bytes > frame.readableBytes()) {
            throw new MalformedPacketException("login start ends early");
        }
        frame.skipBytes(bytes);
    }
}
