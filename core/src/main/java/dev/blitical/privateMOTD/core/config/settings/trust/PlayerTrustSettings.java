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

package dev.blitical.privateMOTD.core.config.settings.trust;

import dev.blitical.privateMOTD.core.config.ConfigException;
import dev.blitical.privateMOTD.core.config.ConfigNode;
import org.jetbrains.annotations.NotNull;

/**
 * Which players are trusted: the {@code trust.players} section. A player is trusted when any enabled rule applies.
 */
public final class PlayerTrustSettings {

    private final boolean whitelist;
    private final boolean operators;
    private final boolean permission;
    private final boolean manual;
    private final boolean joined;
    private final int minPlaytimeMinutes;

    public PlayerTrustSettings(boolean whitelist, boolean operators, boolean permission, boolean manual,
            boolean joined, int minPlaytimeMinutes) {
        if (minPlaytimeMinutes < 0) {
            throw new IllegalArgumentException("minPlaytimeMinutes must not be negative");
        }

        this.whitelist = whitelist;
        this.operators = operators;
        this.permission = permission;
        this.manual = manual;
        this.joined = joined;
        this.minPlaytimeMinutes = minPlaytimeMinutes;
    }

    static @NotNull PlayerTrustSettings read(@NotNull ConfigNode node) throws ConfigException {
        node.warnUnknownKeys("whitelist", "operators", "permission", "manual", "joined", "min_playtime_minutes");

        boolean joined = node.bool("joined", false);
        int minPlaytimeMinutes = node.integer("min_playtime_minutes", 0, 0, Integer.MAX_VALUE);
        if (!joined && minPlaytimeMinutes > 0) {
            node.warn("min_playtime_minutes", "is only used when 'joined' is true");
        }

        return new PlayerTrustSettings(node.bool("whitelist", true), node.bool("operators", true),
                node.bool("permission", false), node.bool("manual", true), joined, minPlaytimeMinutes);
    }

    public boolean whitelist() {
        return whitelist;
    }

    public boolean operators() {
        return operators;
    }

    /**
     * @return whether players with the {@code privatemotd.trusted} permission are trusted
     */
    public boolean permission() {
        return permission;
    }

    /**
     * @return whether players trusted with {@code /privatemotd trust <player>} are trusted
     */
    public boolean manual() {
        return manual;
    }

    public boolean joined() {
        return joined;
    }

    /**
     * @return the playtime a player needs before {@link #joined()} trusts them, or 0 for none
     */
    public int minPlaytimeMinutes() {
        return minPlaytimeMinutes;
    }
}
