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

package dev.blitical.privateMOTD.core.condition;

import org.jetbrains.annotations.NotNull;

import java.util.Objects;

/**
 * An online player count to match: {@code 5}, {@code 5-10}, or a comparison such as {@code >= 20} or {@code < 3}.
 */
final class PlayerCountRange {

    private final int min;
    private final int max;

    private PlayerCountRange(int min, int max) {
        this.min = min;
        this.max = max;
    }

    /**
     * @throws IllegalArgumentException when the text is not a count, a range or a comparison
     */
    static @NotNull PlayerCountRange parse(@NotNull String text) {
        String trimmed = Objects.requireNonNull(text, "text").replace(" ", "");
        try {
            if (trimmed.startsWith(">=")) {
                return new PlayerCountRange(count(trimmed.substring(2)), Integer.MAX_VALUE);
            }
            if (trimmed.startsWith("<=")) {
                return new PlayerCountRange(0, count(trimmed.substring(2)));
            }
            if (trimmed.startsWith(">")) {
                return new PlayerCountRange(count(trimmed.substring(1)) + 1, Integer.MAX_VALUE);
            }
            if (trimmed.startsWith("<")) {
                return new PlayerCountRange(0, count(trimmed.substring(1)) - 1);
            }

            int dash = trimmed.indexOf('-');
            if (dash > 0) {
                return new PlayerCountRange(count(trimmed.substring(0, dash)), count(trimmed.substring(dash + 1)));
            }
            int exact = count(trimmed);
            return new PlayerCountRange(exact, exact);
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException('"' + text + "\" is not a player count such as \"0\", \"5-10\" or "
                    + "\">= 20\"");
        }
    }

    boolean contains(int count) {
        return count >= min && count <= max;
    }

    private static int count(@NotNull String text) {
        int count = Integer.parseInt(text);
        if (count < 0) {
            throw new NumberFormatException("negative count");
        }
        return count;
    }
}
