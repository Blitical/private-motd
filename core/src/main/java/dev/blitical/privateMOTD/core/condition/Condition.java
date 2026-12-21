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

import dev.blitical.privateMOTD.core.config.ConfigException;
import dev.blitical.privateMOTD.core.config.ConfigNode;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.time.DayOfWeek;
import java.time.MonthDay;
import java.time.ZonedDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.Function;

/**
 * A {@code when:} section: every part that is set must match. Parts that are left out match anything.
 */
public final class Condition {

    private static final int MIN_DAY_ABBREVIATION = 3;

    private final @Nullable TimeRange time;
    private final @Nullable Set<DayOfWeek> days;
    private final @Nullable List<DateRange> dates;
    private final @Nullable PlayerCountRange onlinePlayers;

    private Condition(@Nullable TimeRange time, @Nullable Set<DayOfWeek> days, @Nullable List<DateRange> dates,
            @Nullable PlayerCountRange onlinePlayers) {
        this.time = time;
        this.days = days;
        this.dates = dates;
        this.onlinePlayers = onlinePlayers;
    }

    public static @NotNull Condition read(@NotNull ConfigNode node) throws ConfigException {
        node.warnUnknownKeys("time", "days", "dates", "online_players");
        return new Condition(optional(node, "time", TimeRange::parse), readDays(node), readDates(node),
                optional(node, "online_players", PlayerCountRange::parse));
    }

    public boolean matches(@NotNull ConditionContext context) {
        if (onlinePlayers != null && !onlinePlayers.contains(context.onlinePlayers())) {
            return false;
        }
        if (time == null && days == null && dates == null) {
            return true;
        }

        ZonedDateTime now = context.localTime();
        if (time != null && !time.contains(now.toLocalTime())) {
            return false;
        }
        if (days != null && !days.contains(now.getDayOfWeek())) {
            return false;
        }
        return dates == null || matchesAny(dates, MonthDay.from(now));
    }

    private static boolean matchesAny(@NotNull List<DateRange> ranges, @NotNull MonthDay day) {
        for (DateRange range : ranges) {
            if (range.contains(day)) {
                return true;
            }
        }
        return false;
    }

    private static @Nullable Set<DayOfWeek> readDays(@NotNull ConfigNode node) throws ConfigException {
        List<String> rawDays = node.optionalStringList("days");
        if (rawDays == null) {
            return null;
        }

        Set<DayOfWeek> days = EnumSet.noneOf(DayOfWeek.class);
        for (int index = 0; index < rawDays.size(); index++) {
            days.add(parse(node, "days[" + index + ']', rawDays.get(index), Condition::day));
        }
        return Collections.unmodifiableSet(days);
    }

    private static @NotNull DayOfWeek day(@NotNull String text) {
        String name = text.trim().toUpperCase(Locale.ROOT);
        if (name.length() >= MIN_DAY_ABBREVIATION) {
            for (DayOfWeek day : DayOfWeek.values()) {
                if (day.name().startsWith(name)) {
                    return day;
                }
            }
        }
        throw new IllegalArgumentException('"' + text + "\" is not a day such as MONDAY or MON");
    }

    private static @Nullable List<DateRange> readDates(@NotNull ConfigNode node) throws ConfigException {
        List<String> rawDates = node.optionalStringList("dates");
        if (rawDates == null) {
            return null;
        }

        List<DateRange> dates = new ArrayList<>(rawDates.size());
        for (int index = 0; index < rawDates.size(); index++) {
            dates.add(parse(node, "dates[" + index + ']', rawDates.get(index), DateRange::parse));
        }
        return Collections.unmodifiableList(dates);
    }

    private static <T> @Nullable T optional(@NotNull ConfigNode node, @NotNull String key,
            @NotNull Function<String, T> parser) throws ConfigException {
        String raw = node.optionalString(key);
        return raw == null ? null : parse(node, key, raw, parser);
    }

    private static <T> @NotNull T parse(@NotNull ConfigNode node, @NotNull String key, @NotNull String raw,
            @NotNull Function<String, T> parser) throws ConfigException {
        try {
            return parser.apply(raw);
        } catch (IllegalArgumentException exception) {
            throw node.error(key, exception.getMessage());
        }
    }
}
