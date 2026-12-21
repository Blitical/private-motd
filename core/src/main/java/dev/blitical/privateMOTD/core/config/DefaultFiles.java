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

import org.jetbrains.annotations.NotNull;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.net.URLConnection;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * The config files bundled in the jar, installed into the data folder on first start.
 */
final class DefaultFiles {

    static final String CONFIG_FILE = "config.yml";
    static final String MESSAGES_FILE = "messages.yml";
    static final String PROFILES_DIRECTORY = "profiles";
    static final List<String> BUNDLED_PROFILES = Collections.unmodifiableList(Arrays.asList("default", "maintenance"));

    private static final String RESOURCE_ROOT = "defaults/";

    private DefaultFiles() {
    }

    /**
     * Installs config.yml and messages.yml if they are missing, and the bundled profiles only when the profiles
     * folder itself is missing, so a profile the owner deleted on purpose is not recreated.
     */
    static void installMissing(@NotNull Path dataFolder) throws ConfigException {
        try {
            Files.createDirectories(dataFolder);

            for (String file : new String[] {CONFIG_FILE, MESSAGES_FILE}) {
                Path target = dataFolder.resolve(file);
                if (!Files.exists(target)) {
                    Files.write(target, readBundledBytes(file));
                }
            }

            Path profiles = dataFolder.resolve(PROFILES_DIRECTORY);
            if (!Files.exists(profiles)) {
                Files.createDirectories(profiles);
                for (String profile : BUNDLED_PROFILES) {
                    String fileName = profileFile(profile);
                    Files.write(profiles.resolve(fileName), readBundledBytes(PROFILES_DIRECTORY + '/' + fileName));
                }
            }
        } catch (IOException exception) {
            throw new ConfigException("Could not install the default config files into " + dataFolder, exception);
        }
    }

    static @NotNull String readBundled(@NotNull String relativePath) throws ConfigException {
        try {
            return new String(readBundledBytes(relativePath), StandardCharsets.UTF_8);
        } catch (IOException exception) {
            throw new ConfigException("Could not read the bundled " + relativePath, exception);
        }
    }

    static @NotNull String profileFile(@NotNull String profile) {
        return profile + ".yml";
    }

    private static byte @NotNull [] readBundledBytes(@NotNull String relativePath) throws IOException {
        URL resource = DefaultFiles.class.getClassLoader().getResource(RESOURCE_ROOT + relativePath);
        if (resource == null) {
            throw new IOException("The jar does not contain " + RESOURCE_ROOT + relativePath);
        }

        // Cached jar connections serve stale or closed files after a plugin reload.
        URLConnection connection = resource.openConnection();
        connection.setUseCaches(false);
        try (InputStream input = connection.getInputStream()) {
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            byte[] buffer = new byte[8192];
            int read;
            while ((read = input.read(buffer)) != -1) {
                output.write(buffer, 0, read);
            }
            return output.toByteArray();
        }
    }
}
