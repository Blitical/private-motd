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

package dev.blitical.privateMOTD.adapter.bukkit.config;

import dev.blitical.privateMOTD.core.config.ConfigException;
import dev.blitical.privateMOTD.core.config.ConfigFileReader;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Parses YAML with Bukkit's own {@link YamlConfiguration}, whose API is the same from 1.8.8 to today even though
 * the SnakeYAML version underneath changed.
 */
public final class BukkitYamlReader implements ConfigFileReader {

    @Override
    public @NotNull Map<String, Object> read(@NotNull String content, @NotNull String sourceName)
            throws ConfigException {
        YamlConfiguration yaml = new YamlConfiguration();
        try {
            yaml.loadFromString(content);
        } catch (InvalidConfigurationException exception) {
            throw new ConfigException(sourceName + " is not valid YAML: " + exception.getMessage(), exception);
        }
        return toMap(yaml);
    }

    private static @NotNull Map<String, Object> toMap(@NotNull ConfigurationSection section) {
        Map<String, Object> values = new LinkedHashMap<>();
        for (Map.Entry<String, Object> entry : section.getValues(false).entrySet()) {
            values.put(entry.getKey(), toPlain(entry.getValue()));
        }
        return values;
    }

    private static @Nullable Object toPlain(@Nullable Object raw) {
        if (raw instanceof ConfigurationSection) {
            return toMap((ConfigurationSection) raw);
        }
        if (raw instanceof List) {
            List<Object> entries = new ArrayList<>();
            for (Object entry : (List<?>) raw) {
                entries.add(toPlain(entry));
            }
            return entries;
        }
        if (raw instanceof Map) {
            Map<String, Object> entries = new LinkedHashMap<>();
            for (Map.Entry<?, ?> entry : ((Map<?, ?>) raw).entrySet()) {
                entries.put(String.valueOf(entry.getKey()), toPlain(entry.getValue()));
            }
            return entries;
        }
        return raw;
    }
}
