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

import dev.blitical.privateMOTD.core.config.Configuration;
import dev.blitical.privateMOTD.core.config.ConfigurationManager;
import dev.blitical.privateMOTD.core.config.profile.Profile;
import dev.blitical.privateMOTD.core.config.settings.ScheduledProfile;
import dev.blitical.privateMOTD.core.trust.ServerAccess;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;
import java.util.function.LongSupplier;

/**
 * Works out which profile is in effect: the first scheduled profile whose condition matches, otherwise the one
 * selected with the profile command.
 */
public final class ProfileSchedule {

    private final @NotNull ConfigurationManager configuration;
    private final @NotNull ServerAccess serverAccess;
    private final @NotNull LongSupplier clock;

    public ProfileSchedule(@NotNull ConfigurationManager configuration, @NotNull ServerAccess serverAccess,
            @NotNull LongSupplier clock) {
        this.configuration = Objects.requireNonNull(configuration, "configuration");
        this.serverAccess = Objects.requireNonNull(serverAccess, "serverAccess");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    /**
     * @param onlinePlayers the player count to check conditions against
     */
    public @NotNull ConditionContext context(int onlinePlayers) {
        return new ConditionContext(clock.getAsLong(), configuration.settings().schedule().timeZone(), onlinePlayers);
    }

    /**
     * @return a context with the online player count the server last reported
     */
    public @NotNull ConditionContext context() {
        return context(serverAccess.current().onlinePlayers());
    }

    public @NotNull Profile current(@NotNull ConditionContext context) {
        Profile scheduled = scheduled(context);
        return scheduled == null ? configuration.activeProfile() : scheduled;
    }

    /**
     * @return the scheduled profile whose condition matches, or {@code null} when the selected profile applies
     */
    public @Nullable Profile scheduled(@NotNull ConditionContext context) {
        Configuration current = configuration.configuration();
        for (ScheduledProfile entry : current.settings().schedule().profiles()) {
            if (entry.when().matches(context)) {
                return current.profile(entry.profileName());
            }
        }
        return null;
    }
}
