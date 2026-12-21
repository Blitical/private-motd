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

import dev.blitical.privateMOTD.core.config.profile.Profile;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Owns the live configuration and the active profile. Both are swapped together in one atomic step, so readers on
 * any thread always see a consistent pair without locking.
 */
public final class ConfigurationManager {

    private final @NotNull ConfigurationLoader loader;
    private final @NotNull Logger logger;
    private final @NotNull AtomicReference<State> state = new AtomicReference<>();

    public ConfigurationManager(@NotNull ConfigurationLoader loader, @NotNull Logger logger) {
        this.loader = Objects.requireNonNull(loader, "loader");
        this.logger = Objects.requireNonNull(logger, "logger");
    }

    /**
     * Loads the owner's files, or falls back to the bundled defaults when they are broken, so the plugin always
     * starts with a safe configuration instead of exposing the server's own MOTD.
     */
    public void load(@Nullable String preferredProfile) {
        Configuration configuration;
        try {
            configuration = loader.load();
        } catch (ConfigException exception) {
            logger.log(Level.SEVERE, "Could not load the configuration, so the bundled defaults are used until it "
                    + "is fixed and reloaded: " + exception.getMessage(), exception.getCause());
            configuration = loadBundled();
        }
        state.set(activate(configuration, preferredProfile));
    }

    /**
     * Reloads every file. On failure the current configuration stays active.
     *
     * @return whether the new files were applied
     */
    public boolean reload() {
        Configuration configuration;
        try {
            configuration = loader.load();
        } catch (ConfigException exception) {
            logger.log(Level.SEVERE, "Could not reload the configuration, so the current one stays active: "
                    + exception.getMessage(), exception.getCause());
            return false;
        }

        state.set(activate(configuration, activeProfile().name()));
        return true;
    }

    /**
     * @return whether a profile with that name exists and is now active
     */
    public boolean switchProfile(@NotNull String profileName) {
        Objects.requireNonNull(profileName, "profileName");

        while (true) {
            State current = current();
            Profile profile = current.configuration.profile(profileName);
            if (profile == null) {
                return false;
            }
            if (state.compareAndSet(current, new State(current.configuration, profile))) {
                return true;
            }
        }
    }

    public @NotNull Configuration configuration() {
        return current().configuration;
    }

    public @NotNull PluginSettings settings() {
        return current().configuration.settings();
    }

    public @NotNull Profile activeProfile() {
        return current().activeProfile;
    }

    private @NotNull State activate(@NotNull Configuration configuration, @Nullable String preferredProfile) {
        if (preferredProfile != null) {
            Profile preferred = configuration.profile(preferredProfile);
            if (preferred != null) {
                return new State(configuration, preferred);
            }
            logger.warning("The profile \"" + preferredProfile + "\" no longer exists, so the default profile \""
                    + configuration.settings().defaultProfile() + "\" is active");
        }
        return new State(configuration, configuration.defaultProfile());
    }

    private @NotNull Configuration loadBundled() {
        try {
            return loader.loadBundled();
        } catch (ConfigException exception) {
            throw new IllegalStateException("The bundled configuration is invalid", exception);
        }
    }

    private @NotNull State current() {
        State current = state.get();
        if (current == null) {
            throw new IllegalStateException("The configuration has not been loaded yet");
        }
        return current;
    }

    private static final class State {

        private final @NotNull Configuration configuration;
        private final @NotNull Profile activeProfile;

        private State(@NotNull Configuration configuration, @NotNull Profile activeProfile) {
            this.configuration = configuration;
            this.activeProfile = activeProfile;
        }
    }
}
