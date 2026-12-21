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

import java.time.DateTimeException;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * The {@code schedule} section of config.yml: the time zone conditions use, and profiles that switch by themselves.
 */
public final class ScheduleSettings {

    private static final String SERVER_TIME_ZONE = "server";

    private final @NotNull ZoneId timeZone;
    private final @NotNull List<ScheduledProfile> profiles;

    public ScheduleSettings(@NotNull ZoneId timeZone, @NotNull List<ScheduledProfile> profiles) {
        this.timeZone = Objects.requireNonNull(timeZone, "timeZone");
        this.profiles = Collections.unmodifiableList(new ArrayList<>(Objects.requireNonNull(profiles, "profiles")));
    }

    public static @NotNull ScheduleSettings read(@NotNull ConfigNode node) throws ConfigException {
        node.warnUnknownKeys("time_zone", "profiles");
        return new ScheduleSettings(readTimeZone(node), readProfiles(node));
    }

    public @NotNull ZoneId timeZone() {
        return timeZone;
    }

    /**
     * @return the scheduled profiles in order; the first whose condition matches is active
     */
    public @NotNull List<ScheduledProfile> profiles() {
        return profiles;
    }

    private static @NotNull ZoneId readTimeZone(@NotNull ConfigNode node) throws ConfigException {
        String name = node.string("time_zone", SERVER_TIME_ZONE).trim();
        if (name.equalsIgnoreCase(SERVER_TIME_ZONE)) {
            return ZoneId.systemDefault();
        }
        try {
            return ZoneId.of(name);
        } catch (DateTimeException exception) {
            throw node.error("time_zone", '"' + name + "\" is not a time zone such as \"Europe/London\" or "
                    + "\"America/New_York\"");
        }
    }

    private static @NotNull List<ScheduledProfile> readProfiles(@NotNull ConfigNode node) throws ConfigException {
        List<Object> rawEntries = node.optionalList("profiles");
        if (rawEntries == null) {
            return Collections.emptyList();
        }

        List<ScheduledProfile> profiles = new ArrayList<>(rawEntries.size());
        for (int index = 0; index < rawEntries.size(); index++) {
            Object rawEntry = rawEntries.get(index);
            if (!(rawEntry instanceof Map)) {
                throw node.error("profiles[" + index + ']', "must be a section with 'profile' and 'when'");
            }
            profiles.add(ScheduledProfile.read(node.listEntry("profiles", index, (Map<?, ?>) rawEntry)));
        }
        return profiles;
    }
}
