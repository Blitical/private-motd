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

import org.jetbrains.annotations.NotNull;

import java.util.Objects;
import java.util.UUID;

/**
 * What PrivateMOTD remembers about a player who has joined. Immutable: every change makes a copy.
 */
public final class PlayerRecord {

    private final @NotNull UUID id;
    private final @NotNull String name;
    private final long firstSeenMillis;
    private final long lastSeenMillis;
    private final long playtimeSeconds;
    private final boolean permissionTrusted;
    private final boolean manuallyTrusted;
    private final boolean manuallyDenied;

    public PlayerRecord(@NotNull UUID id, @NotNull String name, long firstSeenMillis, long lastSeenMillis,
            long playtimeSeconds, boolean permissionTrusted, boolean manuallyTrusted, boolean manuallyDenied) {
        this.id = Objects.requireNonNull(id, "id");
        this.name = Objects.requireNonNull(name, "name");
        this.firstSeenMillis = firstSeenMillis;
        this.lastSeenMillis = lastSeenMillis;
        this.playtimeSeconds = playtimeSeconds;
        this.permissionTrusted = permissionTrusted;
        this.manuallyTrusted = manuallyTrusted;
        this.manuallyDenied = manuallyDenied;
    }

    public static @NotNull PlayerRecord firstJoin(@NotNull UUID id, @NotNull String name, long nowMillis) {
        return new PlayerRecord(id, name, nowMillis, nowMillis, 0, false, false, false);
    }

    public @NotNull PlayerRecord withJoin(@NotNull String currentName, long nowMillis, boolean hasPermission) {
        return new PlayerRecord(id, currentName, firstSeenMillis, nowMillis, playtimeSeconds, hasPermission,
                manuallyTrusted, manuallyDenied);
    }

    public @NotNull PlayerRecord withPlaytimeAdded(long seconds) {
        return new PlayerRecord(id, name, firstSeenMillis, lastSeenMillis, playtimeSeconds + seconds,
                permissionTrusted, manuallyTrusted, manuallyDenied);
    }

    public @NotNull PlayerRecord withPermissionTrusted(boolean trusted) {
        return new PlayerRecord(id, name, firstSeenMillis, lastSeenMillis, playtimeSeconds, trusted,
                manuallyTrusted, manuallyDenied);
    }

    public @NotNull PlayerRecord withManuallyTrusted(boolean trusted) {
        return new PlayerRecord(id, name, firstSeenMillis, lastSeenMillis, playtimeSeconds, permissionTrusted,
                trusted, manuallyDenied);
    }

    public @NotNull PlayerRecord withManuallyDenied(boolean denied) {
        return new PlayerRecord(id, name, firstSeenMillis, lastSeenMillis, playtimeSeconds, permissionTrusted,
                manuallyTrusted, denied);
    }

    public @NotNull UUID id() {
        return id;
    }

    /**
     * @return the name the player last joined with
     */
    public @NotNull String name() {
        return name;
    }

    public long firstSeenMillis() {
        return firstSeenMillis;
    }

    public long lastSeenMillis() {
        return lastSeenMillis;
    }

    public long playtimeSeconds() {
        return playtimeSeconds;
    }

    /**
     * @return whether the player had the trusted permission when last checked
     */
    public boolean permissionTrusted() {
        return permissionTrusted;
    }

    public boolean manuallyTrusted() {
        return manuallyTrusted;
    }

    public boolean manuallyDenied() {
        return manuallyDenied;
    }
}
