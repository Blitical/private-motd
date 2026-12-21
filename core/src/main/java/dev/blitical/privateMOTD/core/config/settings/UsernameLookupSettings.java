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

package dev.blitical.privateMOTD.core.config.settings;

import dev.blitical.privateMOTD.core.config.ConfigException;
import dev.blitical.privateMOTD.core.config.ConfigNode;
import org.jetbrains.annotations.NotNull;

/**
 * Mojang username lookups for whitelisted players who renamed: the {@code network.username_lookup} section.
 */
public final class UsernameLookupSettings {

    /**
     * Mojang allows roughly 600 profile lookups per 10 minutes from one address.
     */
    private static final int MAX_LOOKUPS_PER_MINUTE = 60;
    private static final int MAX_CACHE_MINUTES = 7 * 24 * 60;

    private final boolean enabled;
    private final int maxPerMinute;
    private final int cacheMinutes;

    public UsernameLookupSettings(boolean enabled, int maxPerMinute, int cacheMinutes) {
        if (maxPerMinute < 1 || cacheMinutes < 1) {
            throw new IllegalArgumentException("Username lookup limits must be positive");
        }

        this.enabled = enabled;
        this.maxPerMinute = maxPerMinute;
        this.cacheMinutes = cacheMinutes;
    }

    static @NotNull UsernameLookupSettings read(@NotNull ConfigNode node) throws ConfigException {
        node.warnUnknownKeys("enabled", "max_per_minute", "cache_minutes");
        return new UsernameLookupSettings(node.bool("enabled", false),
                node.integer("max_per_minute", 20, 1, MAX_LOOKUPS_PER_MINUTE),
                node.integer("cache_minutes", 60, 1, MAX_CACHE_MINUTES));
    }

    public boolean enabled() {
        return enabled;
    }

    public int maxPerMinute() {
        return maxPerMinute;
    }

    /**
     * @return how long a result is remembered, including "no such player"
     */
    public int cacheMinutes() {
        return cacheMinutes;
    }
}
