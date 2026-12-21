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

package dev.blitical.privateMOTD.core.trust;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/**
 * An immutable snapshot of the server's whitelist, operators and bans, rebuilt on the server thread so pings and
 * logins on network threads can read it without touching server APIs.
 */
public final class AccessLists {

    public static final AccessLists EMPTY = new AccessLists(false, true, Collections.<UUID, String>emptyMap(),
            Collections.<UUID>emptySet(), Collections.<UUID>emptySet(), Collections.<String>emptySet(), 0);

    private final boolean whitelistEnforced;
    private final boolean onlineMode;
    private final @NotNull Set<UUID> whitelisted;
    private final @NotNull Map<String, UUID> whitelistedByName;
    private final @NotNull Set<UUID> operators;
    private final @NotNull Set<UUID> bannedPlayers;
    private final @NotNull Set<String> bannedAddresses;
    private final int onlinePlayers;

    /**
     * @param whitelisted the whitelisted players and their names as stored in the whitelist, which may be stale
     */
    public AccessLists(boolean whitelistEnforced, boolean onlineMode, @NotNull Map<UUID, String> whitelisted,
            @NotNull Set<UUID> operators, @NotNull Set<UUID> bannedPlayers, @NotNull Set<String> bannedAddresses,
            int onlinePlayers) {
        Objects.requireNonNull(whitelisted, "whitelisted");
        Map<String, UUID> byName = new HashMap<>();
        for (Map.Entry<UUID, String> entry : whitelisted.entrySet()) {
            if (entry.getValue() != null) {
                byName.put(entry.getValue().toLowerCase(Locale.ROOT), entry.getKey());
            }
        }

        this.whitelistEnforced = whitelistEnforced;
        this.onlineMode = onlineMode;
        this.whitelisted = Collections.unmodifiableSet(new HashSet<>(whitelisted.keySet()));
        this.whitelistedByName = Collections.unmodifiableMap(byName);
        this.operators = Collections.unmodifiableSet(new HashSet<>(Objects.requireNonNull(operators, "operators")));
        this.bannedPlayers = Collections.unmodifiableSet(new HashSet<>(
                Objects.requireNonNull(bannedPlayers, "bannedPlayers")));
        this.bannedAddresses = Collections.unmodifiableSet(new HashSet<>(
                Objects.requireNonNull(bannedAddresses, "bannedAddresses")));
        this.onlinePlayers = onlinePlayers;
    }

    /**
     * @return whether the server only lets whitelisted players join
     */
    public boolean whitelistEnforced() {
        return whitelistEnforced;
    }

    /**
     * @return whether the server authenticates players with Mojang; offline servers derive UUIDs from names
     */
    public boolean onlineMode() {
        return onlineMode;
    }

    public boolean isWhitelisted(@NotNull UUID playerId) {
        return whitelisted.contains(playerId);
    }

    /**
     * @return the whitelisted player stored under that name, which may be an old name of theirs
     */
    public @Nullable UUID whitelistedByName(@NotNull String name) {
        return whitelistedByName.get(name.toLowerCase(Locale.ROOT));
    }

    public boolean isOperator(@NotNull UUID playerId) {
        return operators.contains(playerId);
    }

    public boolean isBanned(@NotNull UUID playerId) {
        return bannedPlayers.contains(playerId);
    }

    public boolean isAddressBanned(@NotNull String address) {
        return bannedAddresses.contains(address);
    }

    public int onlinePlayers() {
        return onlinePlayers;
    }
}
