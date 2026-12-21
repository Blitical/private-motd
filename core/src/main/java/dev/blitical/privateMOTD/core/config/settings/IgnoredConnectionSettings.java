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
 * Limits on connections held open without a reply: the {@code network.ignored_connections} section. Once a limit is
 * reached, further ignored connections are closed straight away instead of being held.
 */
public final class IgnoredConnectionSettings {

    private final int timeoutSeconds;
    private final int maxPerAddress;
    private final int maxTotal;

    public IgnoredConnectionSettings(int timeoutSeconds, int maxPerAddress, int maxTotal) {
        if (timeoutSeconds < 1 || maxPerAddress < 1 || maxTotal < 1) {
            throw new IllegalArgumentException("Ignored connection limits must be positive");
        }

        this.timeoutSeconds = timeoutSeconds;
        this.maxPerAddress = maxPerAddress;
        this.maxTotal = maxTotal;
    }

    static @NotNull IgnoredConnectionSettings read(@NotNull ConfigNode node) throws ConfigException {
        node.warnUnknownKeys("timeout_seconds", "max_per_address", "max_total");

        int maxPerAddress = node.integer("max_per_address", 16, 1, 1000);
        int maxTotal = node.integer("max_total", 256, 1, 100_000);
        if (maxPerAddress > maxTotal) {
            node.warn("max_per_address", "is higher than max_total, so max_total is the real limit");
        }
        return new IgnoredConnectionSettings(node.integer("timeout_seconds", 30, 1, 300), maxPerAddress, maxTotal);
    }

    public int timeoutSeconds() {
        return timeoutSeconds;
    }

    public int maxPerAddress() {
        return maxPerAddress;
    }

    public int maxTotal() {
        return maxTotal;
    }
}
