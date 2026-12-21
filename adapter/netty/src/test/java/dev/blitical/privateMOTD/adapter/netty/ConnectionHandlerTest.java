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

package dev.blitical.privateMOTD.adapter.netty;

import dev.blitical.privateMOTD.core.PrivateMotdRuntime;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import io.netty.channel.Channel;
import io.netty.channel.embedded.EmbeddedChannel;
import io.netty.channel.local.LocalServerChannel;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.yaml.snakeyaml.Yaml;

import java.net.InetSocketAddress;
import java.net.SocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Collections;
import java.util.List;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConnectionHandlerTest {

    private static final String STRANGER = "10.0.0.9";
    private static final String TRUSTED = "127.0.0.1";
    private static final byte[] STATUS_HANDSHAKE = {6, 0, 47, 0, 0, 0, 1};

    private PrivateMotdRuntime runtime;
    private NetworkLayer layer;

    @BeforeEach
    void setUp(@TempDir Path folder) {
        runtime = PrivateMotdRuntime.start(folder, (content, sourceName) -> new Yaml().load(content),
                Logger.getAnonymousLogger(), "test", false, true);
        layer = new NetworkLayer(runtime.services(), false);
        assertTrue(layer.install(new FakeServer()));
    }

    @AfterEach
    void tearDown() {
        runtime.close();
    }

    @Test
    void strangersGetSilenceWhateverTheySend() {
        assertIgnored(STATUS_HANDSHAKE);
        assertIgnored(new byte[] {0, 6, 0, 47, 0, 0, 0, 1});
        assertIgnored(new byte[] {2, 9, 9, 0, 0});
        assertIgnored(new byte[] {6, 0, 47, 0, 0, 0, 9});
        assertIgnored(new byte[] {(byte) 0xFE, 1});
        assertIgnored(("GET / HTTP/1.1\r\nHost: localhost\r\nUser-Agent: scanner/1.0 with a long enough name\r\n\r\n")
                .getBytes(StandardCharsets.US_ASCII));
    }

    @Test
    void clientsThatLeaveFreeTheirSlot() {
        for (int ping = 0; ping < 50; ping++) {
            assertIgnored(STATUS_HANDSHAKE);
        }
    }

    @Test
    void trustedAddressesReachTheServer() {
        assertNotNull(send(TRUSTED, STATUS_HANDSHAKE).readInbound());
        assertNotNull(send(TRUSTED, new byte[] {2, 9, 9}).readInbound());
    }

    private void assertIgnored(byte[] data) {
        EmbeddedChannel channel = send(STRANGER, data);
        assertNull(channel.readInbound());
        assertTrue(channel.isOpen());
        channel.close();
    }

    private EmbeddedChannel send(String address, byte[] data) {
        EmbeddedChannel channel = new EmbeddedChannel(new ConnectionHandler(layer)) {
            @Override
            public SocketAddress remoteAddress() {
                return new InetSocketAddress(address, 50000);
            }
        };
        ByteBuf buffer = Unpooled.copiedBuffer(data);
        channel.writeInbound(buffer);
        return channel;
    }

    private static final class FakeServer {

        private final FakeListener listener = new FakeListener();
    }

    private static final class FakeListener {

        private final List<Channel> channels = Collections.singletonList(new LocalServerChannel());
    }
}
