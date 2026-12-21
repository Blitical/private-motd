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

package dev.blitical.privateMOTD.core.player;

import dev.blitical.privateMOTD.core.address.KnownAddressRegistry;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.net.InetAddress;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.TimeUnit;
import java.util.function.LongSupplier;

/**
 * Records joins, the addresses players join from and their playtime. Platforms forward their join and quit events
 * here, from any thread.
 */
public final class PlayerSessions {

    public static final String TRUSTED_PERMISSION = "privatemotd.trusted";

    private final @NotNull PlayerDirectory players;
    private final @NotNull KnownAddressRegistry addresses;
    private final @NotNull LongSupplier clock;
    private final @NotNull ConcurrentMap<UUID, Long> sessionStarts = new ConcurrentHashMap<>();

    public PlayerSessions(@NotNull PlayerDirectory players, @NotNull KnownAddressRegistry addresses,
            @NotNull LongSupplier clock) {
        this.players = Objects.requireNonNull(players, "players");
        this.addresses = Objects.requireNonNull(addresses, "addresses");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    /**
     * @param address the address the player joined from, or {@code null} when the platform does not know it
     */
    public void join(@NotNull UUID playerId, @NotNull String name, @Nullable InetAddress address,
            boolean hasTrustedPermission) {
        long now = clock.getAsLong();
        players.recordJoin(playerId, name, now, hasTrustedPermission);
        Long replacedStart = sessionStarts.put(playerId, now);
        if (replacedStart != null) {
            players.addPlaytime(playerId, elapsedSeconds(replacedStart, now));
        }
        if (address != null) {
            addresses.remember(address, playerId, now);
        }
    }

    public void quit(@NotNull UUID playerId) {
        Long start = sessionStarts.remove(playerId);
        if (start != null) {
            players.addPlaytime(playerId, elapsedSeconds(start, clock.getAsLong()));
        }
    }

    /**
     * Saves the playtime of everyone online so far, so a crash loses at most one interval.
     */
    public void flushPlaytime() {
        long now = clock.getAsLong();
        Map<UUID, Long> secondsByPlayer = new HashMap<>();
        for (UUID playerId : sessionStarts.keySet()) {
            sessionStarts.computeIfPresent(playerId, (ignored, start) -> {
                long seconds = elapsedSeconds(start, now);
                if (seconds <= 0) {
                    return start;
                }
                secondsByPlayer.put(playerId, seconds);
                return start + TimeUnit.SECONDS.toMillis(seconds);
            });
        }
        if (!secondsByPlayer.isEmpty()) {
            players.addPlaytime(secondsByPlayer);
        }
    }

    public void refreshPermission(@NotNull UUID playerId, boolean hasTrustedPermission) {
        players.setPermissionTrusted(playerId, hasTrustedPermission);
    }

    private static long elapsedSeconds(long startMillis, long nowMillis) {
        return TimeUnit.MILLISECONDS.toSeconds(Math.max(0, nowMillis - startMillis));
    }
}
