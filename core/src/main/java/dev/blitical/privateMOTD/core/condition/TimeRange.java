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

import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.Objects;

/**
 * A daily time window such as {@code 22:00-06:00}, which may wrap past midnight. The end is exclusive.
 */
final class TimeRange {

    private final @NotNull LocalTime start;
    private final @NotNull LocalTime end;

    private TimeRange(@NotNull LocalTime start, @NotNull LocalTime end) {
        this.start = start;
        this.end = end;
    }

    /**
     * @throws IllegalArgumentException when the text is not two {@code HH:mm} times joined by '-'
     */
    static @NotNull TimeRange parse(@NotNull String text) {
        Objects.requireNonNull(text, "text");
        String[] parts = text.split("-", -1);
        if (parts.length != 2) {
            throw new IllegalArgumentException('"' + text + "\" is not a time range such as \"18:00-23:30\"");
        }
        try {
            return new TimeRange(LocalTime.parse(parts[0].trim()), LocalTime.parse(parts[1].trim()));
        } catch (DateTimeParseException exception) {
            throw new IllegalArgumentException('"' + text + "\" needs 24-hour times such as \"18:00-23:30\"");
        }
    }

    boolean contains(@NotNull LocalTime time) {
        if (start.isBefore(end)) {
            return !time.isBefore(start) && time.isBefore(end);
        }
        return !time.isBefore(start) || time.isBefore(end);
    }
}
