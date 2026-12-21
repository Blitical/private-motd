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
import dev.blitical.privateMOTD.core.message.Messages;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * One fully loaded and validated snapshot: config.yml, messages.yml and every resolved profile.
 */
public final class Configuration {

    private final @NotNull PluginSettings settings;
    private final @NotNull Messages messages;
    private final @NotNull Map<String, Profile> profiles;

    Configuration(@NotNull PluginSettings settings, @NotNull Messages messages,
            @NotNull Map<String, Profile> profiles) {
        this.settings = Objects.requireNonNull(settings, "settings");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.profiles = Collections.unmodifiableMap(new LinkedHashMap<>(Objects.requireNonNull(profiles, "profiles")));
        if (!this.profiles.containsKey(settings.defaultProfile())) {
            throw new IllegalArgumentException("Missing default profile " + settings.defaultProfile());
        }
    }

    public @NotNull PluginSettings settings() {
        return settings;
    }

    public @NotNull Messages messages() {
        return messages;
    }

    public @Nullable Profile profile(@NotNull String name) {
        return profiles.get(name);
    }

    public @NotNull Profile defaultProfile() {
        return Objects.requireNonNull(profiles.get(settings.defaultProfile()));
    }

    public @NotNull Set<String> profileNames() {
        return profiles.keySet();
    }
}
