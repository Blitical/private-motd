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
import io.netty.buffer.Unpooled;
import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * Login Start changed shape in 1.19, 1.19.1, 1.19.3 and 1.20.2; misreading it would let strangers through or lock
 * whitelisted players out.
 */
class LoginStartTest {

    private static final UUID PLAYER = UUID.fromString("069a79f4-44e9-4726-a5be-fca90e38aaf5");

    @Test
    void readsEveryProtocolShape() throws MalformedPacketException {
        assertParsed(47, null, loginStart(47, false, false));
        assertParsed(759, null, loginStart(759, true, false));
        assertParsed(760, PLAYER, loginStart(760, true, true));
        assertParsed(760, null, loginStart(760, false, false));
        assertParsed(763, PLAYER, loginStart(763, false, true));
        assertParsed(774, PLAYER, loginStart(774, false, true));
    }

    @Test
    void waitsForTheWholePacketAfterTheHandshake() throws MalformedPacketException {
        ByteBuf handshake = handshake(763);
        int handshakeLength = handshake.readableBytes();
        ByteBuf login = loginStart(763, false, true);
        ByteBuf partial = Unpooled.buffer().writeBytes(handshake).writeBytes(login, 0, login.readableBytes() - 3);

        Handshake parsed = Handshake.peek(partial);
        assertEquals(handshakeLength, parsed.length());
        assertEquals(Handshake.LOGIN, parsed.nextState());
        assertNull(LoginStart.peek(partial, parsed.length(), 763));

        partial.writeBytes(login, login.readableBytes() - 3, 3);
        assertEquals(PLAYER, LoginStart.peek(partial, parsed.length(), 763).playerId());
    }

    private static void assertParsed(int protocol, UUID expectedId, ByteBuf frame) throws MalformedPacketException {
        LoginStart login = LoginStart.peek(frame, 0, protocol);
        assertEquals("Notch", login.name(), "protocol " + protocol);
        assertEquals(expectedId, login.playerId(), "protocol " + protocol);
    }

    private static ByteBuf loginStart(int protocol, boolean signature, boolean uuid) {
        ByteBuf body = Unpooled.buffer();
        ProtocolBuffers.writeVarInt(body, 0x00);
        writeString(body, "Notch");
        if (protocol == 759 || protocol == 760) {
            body.writeBoolean(signature);
            if (signature) {
                body.writeLong(123L);
                ProtocolBuffers.writeVarInt(body, 3);
                body.writeBytes(new byte[] {1, 2, 3});
                ProtocolBuffers.writeVarInt(body, 2);
                body.writeBytes(new byte[] {4, 5});
            }
        }
        if (protocol >= 760 && protocol < 764) {
            body.writeBoolean(uuid);
        }
        if (uuid) {
            body.writeLong(PLAYER.getMostSignificantBits()).writeLong(PLAYER.getLeastSignificantBits());
        }
        return frame(body);
    }

    private static ByteBuf handshake(int protocol) {
        ByteBuf body = Unpooled.buffer();
        ProtocolBuffers.writeVarInt(body, 0x00);
        ProtocolBuffers.writeVarInt(body, protocol);
        writeString(body, "play.example.com");
        body.writeShort(25565);
        ProtocolBuffers.writeVarInt(body, Handshake.LOGIN);
        return frame(body);
    }

    private static ByteBuf frame(ByteBuf body) {
        ByteBuf frame = Unpooled.buffer();
        ProtocolBuffers.writeVarInt(frame, body.readableBytes());
        return frame.writeBytes(body);
    }

    private static void writeString(ByteBuf out, String text) {
        byte[] bytes = text.getBytes(StandardCharsets.UTF_8);
        ProtocolBuffers.writeVarInt(out, bytes.length);
        out.writeBytes(bytes);
    }
}
