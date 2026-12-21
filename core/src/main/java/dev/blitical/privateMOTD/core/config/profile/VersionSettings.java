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

package dev.blitical.privateMOTD.core.config.profile;

import dev.blitical.privateMOTD.core.config.ConfigException;
import dev.blitical.privateMOTD.core.config.ConfigNode;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Replacing the version text makes clients show it in place of the player count, as in "Maintenance".
 */
public final class VersionSettings {

    private final @Nullable String text;

    public VersionSettings(@Nullable String text) {
        this.text = text;
    }

    static @NotNull VersionSettings read(@NotNull ConfigNode node) throws ConfigException {
        node.warnUnknownKeys("text");
        return new VersionSettings(node.optionalString("text"));
    }

    @NotNull VersionSettings inherit(@NotNull VersionSettings parent) {
        return text != null ? this : parent;
    }

    /**
     * @return the text to show in place of the player count, or {@code null} to show the player count
     */
    public @Nullable String text() {
        return text;
    }
}
