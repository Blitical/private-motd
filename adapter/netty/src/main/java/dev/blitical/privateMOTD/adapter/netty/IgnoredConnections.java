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

import dev.blitical.privateMOTD.core.config.settings.IgnoredConnectionSettings;
import io.netty.channel.ChannelHandlerContext;
import io.netty.channel.ChannelPipeline;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.net.InetAddress;
import java.nio.ByteBuffer;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Keeps ignored connections open without a reply, within limits so a flood of them cannot tie up the server.
 */
final class IgnoredConnections {

    // Bukkit servers and Velocity name their read timeout handlers differently.
    private static final String[] SERVER_TIMEOUT_HANDLERS = {"timeout", "read-timeout"};
    // A single IPv6 customer usually gets a whole /64, so its addresses count as one.
    private static final int CLIENT_ADDRESS_BYTES = 8;

    private final @NotNull ConcurrentMap<ByteBuffer, Integer> perClient = new ConcurrentHashMap<>();
    private final @NotNull AtomicInteger total = new AtomicInteger();

    /**
     * @return a slot to release once the connection closes, or {@code null} when a limit is reached
     */
    @Nullable Slot acquire(@NotNull InetAddress address, @NotNull IgnoredConnectionSettings limits) {
        if (total.incrementAndGet() > limits.maxTotal()) {
            total.decrementAndGet();
            return null;
        }

        ByteBuffer client = client(address);
        boolean[] acquired = new boolean[1];
        perClient.compute(client, (ignored, count) -> {
            int current = count == null ? 0 : count;
            if (current >= limits.maxPerAddress()) {
                return count;
            }
            acquired[0] = true;
            return current + 1;
        });
        if (!acquired[0]) {
            total.decrementAndGet();
            return null;
        }
        return new Slot(client);
    }

    private static @NotNull ByteBuffer client(@NotNull InetAddress address) {
        byte[] bytes = address.getAddress();
        return ByteBuffer.wrap(bytes, 0, Math.min(bytes.length, CLIENT_ADDRESS_BYTES));
    }

    private static void removeServerTimeout(@NotNull ChannelPipeline pipeline) {
        // The server's read timeout would otherwise close ignored connections before our own timeout.
        for (String name : SERVER_TIMEOUT_HANDLERS) {
            if (pipeline.get(name) != null) {
                pipeline.remove(name);
            }
        }
    }

    /**
     * One held connection. Only used on that connection's event loop.
     */
    final class Slot {

        private final @NotNull ByteBuffer client;
        private @Nullable Future<?> timeout;
        private boolean released;

        private Slot(@NotNull ByteBuffer client) {
            this.client = Objects.requireNonNull(client, "client");
        }

        /**
         * Holds the connection until the client leaves or the timeout passes. Reading continues, as a channel that
         * does not read never notices that the client left.
         */
        void hold(@NotNull ChannelHandlerContext context, int timeoutSeconds) {
            context.channel().config().setAutoRead(true);
            removeServerTimeout(context.pipeline());
            timeout = context.executor().schedule(() -> {
                context.close();
            }, timeoutSeconds, TimeUnit.SECONDS);
        }

        void release() {
            if (released) {
                return;
            }
            released = true;

            Future<?> currentTimeout = timeout;
            if (currentTimeout != null) {
                currentTimeout.cancel(false);
            }
            perClient.computeIfPresent(client, (ignored, count) -> count <= 1 ? null : count - 1);
            total.decrementAndGet();
        }
    }
}
