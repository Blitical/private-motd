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

import dev.blitical.privateMOTD.core.condition.Condition;
import dev.blitical.privateMOTD.core.config.ConfigException;
import dev.blitical.privateMOTD.core.config.ConfigNode;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;

/**
 * A profile that becomes active by itself while its condition matches.
 */
public final class ScheduledProfile {

    private final @NotNull String profileName;
    private final @NotNull Condition when;

    public ScheduledProfile(@NotNull String profileName, @NotNull Condition when) {
        this.profileName = Objects.requireNonNull(profileName, "profileName");
        this.when = Objects.requireNonNull(when, "when");
    }

    static @NotNull ScheduledProfile read(@NotNull ConfigNode node) throws ConfigException {
        node.warnUnknownKeys("profile", "when");
        if (!node.has("when")) {
            throw node.error("when", "is missing; a scheduled profile needs a condition");
        }
        return new ScheduledProfile(node.string("profile"), Condition.read(node.section("when")));
    }

    public @NotNull String profileName() {
        return profileName;
    }

    public @NotNull Condition when() {
        return when;
    }
}
