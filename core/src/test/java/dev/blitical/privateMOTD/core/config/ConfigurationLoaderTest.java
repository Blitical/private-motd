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

import dev.blitical.privateMOTD.core.config.profile.PingMode;
import dev.blitical.privateMOTD.core.config.profile.Profile;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.yaml.snakeyaml.Yaml;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The bundled files are the fallback when the owner's files are broken, so they must always load.
 */
class ConfigurationLoaderTest {

    private static final ConfigFileReader YAML = (content, sourceName) -> {
        Map<String, Object> document = new Yaml().load(content);
        return document;
    };

    @Test
    void installsAndLoadsTheBundledFiles(@TempDir Path dataFolder) throws ConfigException {
        Configuration configuration = loader(dataFolder).load();

        assertTrue(Files.isRegularFile(dataFolder.resolve("config.yml")));
        assertTrue(Files.isRegularFile(dataFolder.resolve("messages.yml")));
        assertTrue(Files.isRegularFile(dataFolder.resolve("profiles/default.yml")));
        assertEquals("default", configuration.defaultProfile().name());
        assertEquals(PingMode.IGNORE, configuration.defaultProfile().untrusted().ping());
    }

    @Test
    void maintenanceInheritsFromDefault(@TempDir Path dataFolder) throws ConfigException {
        Profile maintenance = loader(dataFolder).loadBundled().profile("maintenance");

        assertNotNull(maintenance);
        assertEquals("<red>Maintenance", maintenance.trusted().version().text());
        assertEquals(PingMode.IGNORE, maintenance.untrusted().ping());
        assertNotNull(maintenance.trusted().players().hover());
    }

    private static ConfigurationLoader loader(Path dataFolder) {
        return new ConfigurationLoader(dataFolder, YAML, Logger.getAnonymousLogger());
    }
}
