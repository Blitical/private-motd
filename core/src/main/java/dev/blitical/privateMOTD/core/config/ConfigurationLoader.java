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
import dev.blitical.privateMOTD.core.config.profile.ProfileResolver;
import dev.blitical.privateMOTD.core.config.settings.ScheduledProfile;
import dev.blitical.privateMOTD.core.message.Messages;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.logging.Logger;

/**
 * Reads config.yml, messages.yml and profiles/*.yml from the data folder into a validated {@link Configuration}.
 */
public final class ConfigurationLoader {

    private static final String PROFILE_EXTENSION = ".yml";

    private final @NotNull Path dataFolder;
    private final @NotNull ConfigFileReader reader;
    private final @NotNull Logger logger;

    public ConfigurationLoader(@NotNull Path dataFolder, @NotNull ConfigFileReader reader, @NotNull Logger logger) {
        this.dataFolder = Objects.requireNonNull(dataFolder, "dataFolder");
        this.reader = Objects.requireNonNull(reader, "reader");
        this.logger = Objects.requireNonNull(logger, "logger");
    }

    public @NotNull Configuration load() throws ConfigException {
        DefaultFiles.installMissing(dataFolder);

        String configText = readFile(dataFolder.resolve(DefaultFiles.CONFIG_FILE));
        PluginSettings settings = PluginSettings.read(parse(configText, DefaultFiles.CONFIG_FILE));
        String messagesText = readFile(dataFolder.resolve(DefaultFiles.MESSAGES_FILE));
        Messages messages = Messages.read(parse(messagesText, DefaultFiles.MESSAGES_FILE));

        Map<String, Profile> declared = new LinkedHashMap<>();
        for (Path file : profileFiles()) {
            String fileName = file.getFileName().toString();
            String name = fileName.substring(0, fileName.length() - PROFILE_EXTENSION.length());
            String source = DefaultFiles.PROFILES_DIRECTORY + '/' + fileName;
            declared.put(name, Profile.read(name, parse(readFile(file), source)));
        }
        return assemble(settings, messages, declared);
    }

    /**
     * Loads only the files bundled in the jar, as a known-good fallback when the owner's files are broken.
     */
    public @NotNull Configuration loadBundled() throws ConfigException {
        String configText = DefaultFiles.readBundled(DefaultFiles.CONFIG_FILE);
        PluginSettings settings = PluginSettings.read(parse(configText, "bundled " + DefaultFiles.CONFIG_FILE));
        String messagesText = DefaultFiles.readBundled(DefaultFiles.MESSAGES_FILE);
        Messages messages = Messages.read(parse(messagesText, "bundled " + DefaultFiles.MESSAGES_FILE));

        Map<String, Profile> declared = new LinkedHashMap<>();
        for (String name : DefaultFiles.BUNDLED_PROFILES) {
            String source = DefaultFiles.PROFILES_DIRECTORY + '/' + DefaultFiles.profileFile(name);
            declared.put(name, Profile.read(name, parse(DefaultFiles.readBundled(source), "bundled " + source)));
        }
        return assemble(settings, messages, declared);
    }

    private @NotNull Configuration assemble(@NotNull PluginSettings settings, @NotNull Messages messages,
            @NotNull Map<String, Profile> declared) throws ConfigException {
        Map<String, Profile> profiles = ProfileResolver.resolve(declared);
        if (!profiles.containsKey(settings.defaultProfile())) {
            throw new ConfigException(DefaultFiles.CONFIG_FILE, "default_profile", "there is no profile named \""
                    + settings.defaultProfile() + "\"; found " + profiles.keySet());
        }
        List<ScheduledProfile> scheduled = settings.schedule().profiles();
        for (int index = 0; index < scheduled.size(); index++) {
            String name = scheduled.get(index).profileName();
            if (!profiles.containsKey(name)) {
                throw new ConfigException(DefaultFiles.CONFIG_FILE, "schedule.profiles[" + index + "].profile",
                        "there is no profile named \"" + name + "\"; found " + profiles.keySet());
            }
        }
        return new Configuration(settings, messages, profiles);
    }

    private @NotNull List<Path> profileFiles() throws ConfigException {
        Path directory = dataFolder.resolve(DefaultFiles.PROFILES_DIRECTORY);
        List<Path> files = new ArrayList<>();
        try (DirectoryStream<Path> entries = Files.newDirectoryStream(directory, "*" + PROFILE_EXTENSION)) {
            for (Path entry : entries) {
                if (Files.isRegularFile(entry)) {
                    files.add(entry);
                }
            }
        } catch (IOException exception) {
            throw new ConfigException("Could not list the profiles in " + directory, exception);
        }

        Collections.sort(files);
        return files;
    }

    private @NotNull ConfigNode parse(@NotNull String content, @NotNull String source) throws ConfigException {
        return ConfigNode.root(source, reader.read(content, source), logger);
    }

    private static @NotNull String readFile(@NotNull Path file) throws ConfigException {
        try {
            return new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
        } catch (IOException exception) {
            throw new ConfigException("Could not read " + file, exception);
        }
    }
}
