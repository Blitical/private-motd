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
import org.jetbrains.annotations.Nullable;

import java.util.Objects;
import java.util.UUID;

/**
 * What changed about one player since the last save. Only these parts are written, so servers that share a database
 * never undo each other's changes with an outdated copy of the rest.
 */
public final class PlayerChange {

    private final @NotNull UUID playerId;
    private final @Nullable String joinedName;
    private final long joinedMillis;
    private final long playtimeSeconds;
    private final @Nullable Boolean permissionTrusted;
    private final @Nullable Boolean manuallyTrusted;
    private final @Nullable Boolean manuallyDenied;

    private PlayerChange(@NotNull UUID playerId, @Nullable String joinedName, long joinedMillis, long playtimeSeconds,
            @Nullable Boolean permissionTrusted, @Nullable Boolean manuallyTrusted, @Nullable Boolean manuallyDenied) {
        this.playerId = Objects.requireNonNull(playerId, "playerId");
        this.joinedName = joinedName;
        this.joinedMillis = joinedMillis;
        this.playtimeSeconds = playtimeSeconds;
        this.permissionTrusted = permissionTrusted;
        this.manuallyTrusted = manuallyTrusted;
        this.manuallyDenied = manuallyDenied;
    }

    static @NotNull PlayerChange joined(@NotNull UUID playerId, @NotNull String name, long nowMillis,
            boolean hasPermission) {
        return new PlayerChange(playerId, Objects.requireNonNull(name, "name"), nowMillis, 0, hasPermission, null,
                null);
    }

    static @NotNull PlayerChange played(@NotNull UUID playerId, long seconds) {
        return new PlayerChange(playerId, null, 0, seconds, null, null, null);
    }

    static @NotNull PlayerChange permissionTrusted(@NotNull UUID playerId, boolean trusted) {
        return new PlayerChange(playerId, null, 0, 0, trusted, null, null);
    }

    static @NotNull PlayerChange manuallyTrusted(@NotNull UUID playerId, boolean trusted) {
        return new PlayerChange(playerId, null, 0, 0, null, trusted, null);
    }

    static @NotNull PlayerChange manuallyDenied(@NotNull UUID playerId, boolean denied) {
        return new PlayerChange(playerId, null, 0, 0, null, null, denied);
    }

    /**
     * @return this change and the {@code later} one combined
     */
    @NotNull PlayerChange then(@NotNull PlayerChange later) {
        boolean joinedAgain = later.joinedName != null;
        return new PlayerChange(playerId, joinedAgain ? later.joinedName : joinedName,
                joinedAgain ? later.joinedMillis : joinedMillis, playtimeSeconds + later.playtimeSeconds,
                latest(permissionTrusted, later.permissionTrusted), latest(manuallyTrusted, later.manuallyTrusted),
                latest(manuallyDenied, later.manuallyDenied));
    }

    /**
     * @return the changed record, or {@code null} when the player has never joined
     */
    public @Nullable PlayerRecord applyTo(@Nullable PlayerRecord record) {
        PlayerRecord changed = record;
        if (joinedName != null) {
            changed = changed == null
                    ? PlayerRecord.firstJoin(playerId, joinedName, joinedMillis)
                    : changed.withJoin(joinedName, joinedMillis);
        }
        if (changed == null) {
            return null;
        }

        if (playtimeSeconds != 0) {
            changed = changed.withPlaytimeAdded(playtimeSeconds);
        }
        if (permissionTrusted != null) {
            changed = changed.withPermissionTrusted(permissionTrusted);
        }
        if (manuallyTrusted != null) {
            changed = changed.withManuallyTrusted(manuallyTrusted);
        }
        if (manuallyDenied != null) {
            changed = changed.withManuallyDenied(manuallyDenied);
        }
        return changed;
    }

    public @NotNull UUID playerId() {
        return playerId;
    }

    /**
     * @return the name the player joined with, or {@code null} when they did not join
     */
    public @Nullable String joinedName() {
        return joinedName;
    }

    /**
     * @return when the player joined, only meaningful together with {@link #joinedName()}
     */
    public long joinedMillis() {
        return joinedMillis;
    }

    /**
     * @return the seconds to add to the saved playtime
     */
    public long playtimeSeconds() {
        return playtimeSeconds;
    }

    public @Nullable Boolean permissionTrusted() {
        return permissionTrusted;
    }

    public @Nullable Boolean manuallyTrusted() {
        return manuallyTrusted;
    }

    public @Nullable Boolean manuallyDenied() {
        return manuallyDenied;
    }

    private static @Nullable Boolean latest(@Nullable Boolean earlier, @Nullable Boolean later) {
        return later == null ? earlier : later;
    }
}
