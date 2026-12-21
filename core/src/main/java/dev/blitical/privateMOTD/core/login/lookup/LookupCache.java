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

package dev.blitical.privateMOTD.core.login.lookup;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Iterator;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * Remembers which account had a username, up to a fixed number of names.
 */
final class LookupCache {

    private static final int MAX_ENTRIES = 10_000;
    private static final int EVICTED_WHEN_FULL = MAX_ENTRIES / 10;

    private final @NotNull ConcurrentMap<String, Entry> entries = new ConcurrentHashMap<>();

    /**
     * @return what is remembered, or {@code null} when nothing is
     */
    @Nullable Entry get(@NotNull String name, long nowMillis) {
        Entry entry = entries.get(name);
        return entry == null || entry.expiresAtMillis <= nowMillis ? null : entry;
    }

    /**
     * @param playerId the account, or {@code null} when there is none
     */
    synchronized void put(@NotNull String name, @Nullable UUID playerId, long nowMillis, long expiresAtMillis) {
        if (entries.size() >= MAX_ENTRIES) {
            makeRoom(nowMillis);
        }
        entries.put(name, new Entry(playerId, expiresAtMillis));
    }

    private void makeRoom(long nowMillis) {
        entries.values().removeIf(entry -> entry.expiresAtMillis <= nowMillis);

        Iterator<String> names = entries.keySet().iterator();
        while (entries.size() > MAX_ENTRIES - EVICTED_WHEN_FULL && names.hasNext()) {
            names.next();
            names.remove();
        }
    }

    static final class Entry {

        private final @Nullable UUID playerId;
        private final long expiresAtMillis;

        private Entry(@Nullable UUID playerId, long expiresAtMillis) {
            this.playerId = playerId;
            this.expiresAtMillis = expiresAtMillis;
        }

        @Nullable UUID playerId() {
            return playerId;
        }
    }
}
