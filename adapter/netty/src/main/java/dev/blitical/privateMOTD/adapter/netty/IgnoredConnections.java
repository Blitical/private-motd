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

import java.net.InetAddress;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Holds ignored connections open without a reply, so the server looks switched off, and counts them so a flood
 * cannot hold more than the configured limits.
 */
final class IgnoredConnections {

    // Bukkit servers and Velocity name their read timeout handlers differently.
    private static final String[] SERVER_TIMEOUT_HANDLERS = {"timeout", "read-timeout"};

    private final @NotNull ConcurrentMap<InetAddress, Integer> perAddress = new ConcurrentHashMap<>();
    private final @NotNull AtomicInteger total = new AtomicInteger();

    /**
     * Stops reading from the connection and closes it after the timeout, or straight away when a limit is reached.
     *
     * @return whether the connection is held; when {@code true}, {@link #release} must follow once it closes
     */
    boolean hold(@NotNull ChannelHandlerContext context, @NotNull InetAddress address,
            @NotNull IgnoredConnectionSettings limits) {
        if (!tryAcquire(address, limits.maxPerAddress(), limits.maxTotal())) {
            context.close();
            return false;
        }

        context.channel().config().setAutoRead(false);
        removeServerTimeout(context.pipeline());
        context.executor().schedule(() -> {
            context.close();
        }, limits.timeoutSeconds(), TimeUnit.SECONDS);
        return true;
    }

    void release(@NotNull InetAddress address) {
        perAddress.computeIfPresent(address, (ignored, count) -> count <= 1 ? null : count - 1);
        total.decrementAndGet();
    }

    private boolean tryAcquire(@NotNull InetAddress address, int maxPerAddress, int maxTotal) {
        if (total.incrementAndGet() > maxTotal) {
            total.decrementAndGet();
            return false;
        }

        boolean[] acquired = new boolean[1];
        perAddress.compute(address, (ignored, count) -> {
            int current = count == null ? 0 : count;
            if (current >= maxPerAddress) {
                return count;
            }
            acquired[0] = true;
            return current + 1;
        });
        if (!acquired[0]) {
            total.decrementAndGet();
        }
        return acquired[0];
    }

    private static void removeServerTimeout(@NotNull ChannelPipeline pipeline) {
        // The server's read timeout would otherwise close ignored connections before our own timeout.
        for (String name : SERVER_TIMEOUT_HANDLERS) {
            if (pipeline.get(name) != null) {
                pipeline.remove(name);
            }
        }
    }
}
