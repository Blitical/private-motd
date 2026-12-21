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
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ranges that wrap past midnight or the new year are easy to get backwards.
 */
class ConditionTest {

    @Test
    void timeRangesWrapPastMidnight() throws ConfigException {
        Condition night = condition("time", "22:00-06:00");

        assertTrue(night.matches(at(2026, 6, 1, 23, 0, 0)));
        assertTrue(night.matches(at(2026, 6, 1, 5, 59, 0)));
        assertFalse(night.matches(at(2026, 6, 1, 6, 0, 0)));
        assertFalse(night.matches(at(2026, 6, 1, 12, 0, 0)));
    }

    @Test
    void dateRangesWrapPastTheNewYear() throws ConfigException {
        Condition holidays = condition("dates", Arrays.asList("12-31..01-02", "07-04"));

        assertTrue(holidays.matches(at(2026, 12, 31, 12, 0, 0)));
        assertTrue(holidays.matches(at(2027, 1, 2, 12, 0, 0)));
        assertTrue(holidays.matches(at(2026, 7, 4, 12, 0, 0)));
        assertFalse(holidays.matches(at(2027, 1, 3, 12, 0, 0)));
    }

    @Test
    void everyPartMustMatch() throws ConfigException {
        Map<String, Object> values = new HashMap<>();
        values.put("days", Arrays.asList("SAT", "sunday"));
        values.put("online_players", ">= 2");
        Condition busyWeekend = Condition.read(ConfigNode.root("test", values, Logger.getAnonymousLogger()));

        assertTrue(busyWeekend.matches(at(2026, 12, 19, 12, 0, 2)));
        assertFalse(busyWeekend.matches(at(2026, 12, 19, 12, 0, 1)));
        assertFalse(busyWeekend.matches(at(2026, 12, 21, 12, 0, 5)));
    }

    @Test
    void rejectsUnreadableValues() {
        assertThrows(ConfigException.class, () -> condition("time", "6pm-11pm"));
        assertThrows(ConfigException.class, () -> condition("dates", Arrays.asList("25/12")));
        assertThrows(ConfigException.class, () -> condition("days", Arrays.asList("FR")));
        assertThrows(ConfigException.class, () -> condition("online_players", "lots"));
    }

    private static Condition condition(String key, Object value) throws ConfigException {
        Map<String, Object> values = new HashMap<>();
        values.put(key, value);
        return Condition.read(ConfigNode.root("test", values, Logger.getAnonymousLogger()));
    }

    private static ConditionContext at(int year, int month, int day, int hour, int minute, int onlinePlayers) {
        long millis = LocalDateTime.of(year, month, day, hour, minute).toInstant(ZoneOffset.UTC).toEpochMilli();
        return new ConditionContext(millis, ZoneOffset.UTC, onlinePlayers);
    }
}
