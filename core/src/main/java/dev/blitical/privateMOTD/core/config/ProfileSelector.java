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

package dev.blitical.privateMOTD.core.config;

import dev.blitical.privateMOTD.core.storage.PluginStateRepository;
import dev.blitical.privateMOTD.core.storage.StorageException;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;
import java.util.concurrent.Executor;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Switches the active profile and remembers it between restarts.
 */
public final class ProfileSelector {

    private static final String ACTIVE_PROFILE = "active_profile";

    private final @NotNull ConfigurationManager configuration;
    private final @NotNull PluginStateRepository state;
    private final @NotNull Executor writeExecutor;
    private final @NotNull Logger logger;

    public ProfileSelector(@NotNull ConfigurationManager configuration, @NotNull PluginStateRepository state,
            @NotNull Executor writeExecutor, @NotNull Logger logger) {
        this.configuration = Objects.requireNonNull(configuration, "configuration");
        this.state = Objects.requireNonNull(state, "state");
        this.writeExecutor = Objects.requireNonNull(writeExecutor, "writeExecutor");
        this.logger = Objects.requireNonNull(logger, "logger");
    }

    /**
     * Activates the profile saved by the last switch, if it still exists. Blocks, so call it while enabling.
     */
    public void restore() {
        String saved;
        try {
            saved = state.get(ACTIVE_PROFILE);
        } catch (StorageException exception) {
            logger.log(Level.WARNING, "Could not read the saved profile, so the default profile is active",
                    exception);
            return;
        }

        if (saved != null && !configuration.switchProfile(saved)) {
            logger.warning("The saved profile \"" + saved + "\" no longer exists, so the default profile \""
                    + configuration.activeProfile().name() + "\" is active");
        }
    }

    public @NotNull ProfileSwitch select(@NotNull String profileName) {
        Objects.requireNonNull(profileName, "profileName");
        if (configuration.activeProfile().name().equals(profileName)) {
            return ProfileSwitch.ALREADY_ACTIVE;
        }
        if (!configuration.switchProfile(profileName)) {
            return ProfileSwitch.UNKNOWN;
        }

        writeExecutor.execute(() -> {
            try {
                state.set(ACTIVE_PROFILE, profileName);
            } catch (StorageException exception) {
                logger.log(Level.WARNING, "Could not save the active profile, so it resets on restart", exception);
            }
        });
        return ProfileSwitch.SWITCHED;
    }
}
