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

package dev.blitical.privateMOTD.velocity;

import dev.blitical.privateMOTD.core.config.ConfigException;
import dev.blitical.privateMOTD.core.config.ConfigFileReader;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.SafeConstructor;
import org.yaml.snakeyaml.error.YAMLException;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Parses YAML with the SnakeYAML that Velocity bundles, building plain maps, lists and scalars only.
 */
final class VelocityYamlReader implements ConfigFileReader {

    @Override
    public @NotNull Map<String, Object> read(@NotNull String content, @NotNull String sourceName)
            throws ConfigException {
        Object document;
        try {
            document = new Yaml(new SafeConstructor(new LoaderOptions())).load(content);
        } catch (YAMLException exception) {
            throw new ConfigException(sourceName + " is not valid YAML: " + exception.getMessage(), exception);
        }

        if (document == null) {
            return Collections.emptyMap();
        }
        if (!(document instanceof Map)) {
            throw new ConfigException(sourceName + " must contain keys and values at the top level", null);
        }
        return toMap((Map<?, ?>) document);
    }

    // YAML keys such as 200 or true load as numbers and booleans; the configuration expects text.
    private static @NotNull Map<String, Object> toMap(@NotNull Map<?, ?> raw) {
        Map<String, Object> values = new LinkedHashMap<>();
        for (Map.Entry<?, ?> entry : raw.entrySet()) {
            values.put(String.valueOf(entry.getKey()), toPlain(entry.getValue()));
        }
        return values;
    }

    private static @Nullable Object toPlain(@Nullable Object raw) {
        if (raw instanceof Map) {
            return toMap((Map<?, ?>) raw);
        }
        if (raw instanceof List) {
            List<Object> entries = new ArrayList<>();
            for (Object entry : (List<?>) raw) {
                entries.add(toPlain(entry));
            }
            return entries;
        }
        return raw;
    }
}
