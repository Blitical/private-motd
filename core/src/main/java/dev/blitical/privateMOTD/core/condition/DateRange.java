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

import java.time.MonthDay;
import java.time.format.DateTimeParseException;
import java.util.Objects;

/**
 * A day of the year such as {@code 12-25}, or an inclusive range such as {@code 12-24..12-26}, which may wrap past
 * the new year.
 */
final class DateRange {

    private static final String RANGE_SEPARATOR = "..";

    private final @NotNull MonthDay start;
    private final @NotNull MonthDay end;

    private DateRange(@NotNull MonthDay start, @NotNull MonthDay end) {
        this.start = start;
        this.end = end;
    }

    /**
     * @throws IllegalArgumentException when the text is not a {@code MM-DD} date or two joined by ".."
     */
    static @NotNull DateRange parse(@NotNull String text) {
        Objects.requireNonNull(text, "text");
        int separator = text.indexOf(RANGE_SEPARATOR);
        try {
            if (separator < 0) {
                MonthDay day = monthDay(text);
                return new DateRange(day, day);
            }
            return new DateRange(monthDay(text.substring(0, separator)),
                    monthDay(text.substring(separator + RANGE_SEPARATOR.length())));
        } catch (DateTimeParseException exception) {
            throw new IllegalArgumentException('"' + text + "\" is not a date such as \"12-25\" or a range such as "
                    + "\"12-24..12-26\"");
        }
    }

    boolean contains(@NotNull MonthDay day) {
        if (!start.isAfter(end)) {
            return !day.isBefore(start) && !day.isAfter(end);
        }
        return !day.isBefore(start) || !day.isAfter(end);
    }

    private static @NotNull MonthDay monthDay(@NotNull String text) {
        return MonthDay.parse("--" + text.trim());
    }
}
