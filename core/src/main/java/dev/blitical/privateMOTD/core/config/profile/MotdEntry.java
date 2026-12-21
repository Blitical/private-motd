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

import dev.blitical.privateMOTD.core.condition.Condition;
import dev.blitical.privateMOTD.core.condition.ConditionContext;
import dev.blitical.privateMOTD.core.config.ConfigException;
import dev.blitical.privateMOTD.core.config.ConfigNode;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.Objects;

/**
 * One complete MOTD candidate in MiniMessage format, picked by weight against the other entries whose conditions
 * match.
 */
public final class MotdEntry {

    public static final int MAX_LINES = 2;

    private final @NotNull String text;
    private final int weight;
    private final @Nullable Condition when;

    public MotdEntry(@NotNull String text, int weight, @Nullable Condition when) {
        Objects.requireNonNull(text, "text");
        if (weight < 1) {
            throw new IllegalArgumentException("weight must be positive");
        }

        this.text = text;
        this.weight = weight;
        this.when = when;
    }

    /**
     * Reads either the short form {@code - "text"} or the full form {@code - text: "..." weight: 5}.
     */
    static @NotNull MotdEntry read(@NotNull ConfigNode parent, @NotNull String key, int index, @NotNull Object raw)
            throws ConfigException {
        String entryKey = key + '[' + index + ']';
        if (raw instanceof String) {
            return new MotdEntry(validText(parent, entryKey, (String) raw), 1, null);
        }
        if (!(raw instanceof Map)) {
            throw parent.error(entryKey, "must be text, or a section with 'text' and 'weight'");
        }

        ConfigNode entry = parent.listEntry(key, index, (Map<?, ?>) raw);
        entry.warnUnknownKeys("text", "weight", "when");
        Condition when = entry.has("when") ? Condition.read(entry.section("when")) : null;
        return new MotdEntry(validText(entry, "text", entry.string("text")),
                entry.integer("weight", 1, 1, Integer.MAX_VALUE), when);
    }

    public @NotNull String text() {
        return text;
    }

    public int weight() {
        return weight;
    }

    public boolean appliesTo(@NotNull ConditionContext context) {
        return when == null || when.matches(context);
    }

    private static @NotNull String validText(@NotNull ConfigNode node, @NotNull String key, @NotNull String raw)
            throws ConfigException {
        String text = raw;
        while (text.endsWith("\n")) {
            text = text.substring(0, text.length() - 1);
        }

        int lines = text.split("\n", -1).length;
        if (lines > MAX_LINES) {
            throw node.error(key, "has " + lines + " lines, but an MOTD can only show " + MAX_LINES);
        }
        return text;
    }
}
