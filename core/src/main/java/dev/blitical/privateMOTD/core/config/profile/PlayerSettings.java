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

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The player count and hover list. A {@code null} field is unset: it inherits from the parent profile, and falls
 * back to what the server would normally send.
 */
public final class PlayerSettings {

    private final @Nullable PlayerCountMode count;
    private final @Nullable List<String> hover;

    public PlayerSettings(@Nullable PlayerCountMode count, @Nullable List<String> hover) {
        this.count = count;
        this.hover = hover == null ? null : Collections.unmodifiableList(new ArrayList<>(hover));
    }

    static @NotNull PlayerSettings read(@NotNull ConfigNode node) throws ConfigException {
        node.warnUnknownKeys("count", "hover");
        return new PlayerSettings(node.optionalEnum("count", PlayerCountMode.class), node.optionalStringList("hover"));
    }

    @NotNull PlayerSettings inherit(@NotNull PlayerSettings parent) {
        return new PlayerSettings(count != null ? count : parent.count, hover != null ? hover : parent.hover);
    }

    public @NotNull PlayerCountMode count() {
        return count == null ? PlayerCountMode.REAL : count;
    }

    /**
     * @return the hover lines, an empty list to show nothing, or {@code null} to show the real players
     */
    public @Nullable List<String> hover() {
        return hover;
    }
}
