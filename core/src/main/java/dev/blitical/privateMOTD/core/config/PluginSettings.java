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

import dev.blitical.privateMOTD.core.config.settings.NetworkSettings;
import dev.blitical.privateMOTD.core.config.settings.ScheduleSettings;
import dev.blitical.privateMOTD.core.config.settings.StorageSettings;
import dev.blitical.privateMOTD.core.config.settings.trust.TrustSettings;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;

/**
 * Everything in config.yml: the settings that stay the same whichever profile is active.
 */
public final class PluginSettings {

    public static final int CONFIG_VERSION = 1;

    private final @NotNull String defaultProfile;
    private final @NotNull TrustSettings trust;
    private final @NotNull NetworkSettings network;
    private final @NotNull StorageSettings storage;
    private final @NotNull ScheduleSettings schedule;

    public PluginSettings(@NotNull String defaultProfile, @NotNull TrustSettings trust,
            @NotNull NetworkSettings network, @NotNull StorageSettings storage, @NotNull ScheduleSettings schedule) {
        this.defaultProfile = Objects.requireNonNull(defaultProfile, "defaultProfile");
        this.trust = Objects.requireNonNull(trust, "trust");
        this.network = Objects.requireNonNull(network, "network");
        this.storage = Objects.requireNonNull(storage, "storage");
        this.schedule = Objects.requireNonNull(schedule, "schedule");
    }

    public static @NotNull PluginSettings read(@NotNull ConfigNode root) throws ConfigException {
        root.warnUnknownKeys("config_version", "default_profile", "trust", "network", "schedule", "storage");

        int configVersion = root.integer("config_version");
        if (configVersion != CONFIG_VERSION) {
            throw root.error("config_version", "this version of PrivateMOTD reads config_version " + CONFIG_VERSION
                    + ", not " + configVersion);
        }

        return new PluginSettings(root.string("default_profile", "default"), TrustSettings.read(root.section("trust")),
                NetworkSettings.read(root.section("network")), StorageSettings.read(root.section("storage")),
                ScheduleSettings.read(root.section("schedule")));
    }

    public @NotNull String defaultProfile() {
        return defaultProfile;
    }

    public @NotNull TrustSettings trust() {
        return trust;
    }

    public @NotNull NetworkSettings network() {
        return network;
    }

    public @NotNull StorageSettings storage() {
        return storage;
    }

    public @NotNull ScheduleSettings schedule() {
        return schedule;
    }
}
