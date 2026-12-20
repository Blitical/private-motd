package dev.blitical.privateMOTD.adapter.netty;

import org.jetbrains.annotations.NotNull;

import java.net.InetAddress;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Counts the connections held open without a reply, so a flood cannot hold more than the configured limits.
 */
final class IgnoredConnections {

    private final @NotNull ConcurrentMap<InetAddress, Integer> perAddress = new ConcurrentHashMap<>();
    private final @NotNull AtomicInteger total = new AtomicInteger();

    /**
     * @return whether the connection may be held; when {@code true}, {@link #release} must follow
     */
    boolean tryAcquire(@NotNull InetAddress address, int maxPerAddress, int maxTotal) {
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

    void release(@NotNull InetAddress address) {
        perAddress.computeIfPresent(address, (ignored, count) -> count <= 1 ? null : count - 1);
        total.decrementAndGet();
    }
}
