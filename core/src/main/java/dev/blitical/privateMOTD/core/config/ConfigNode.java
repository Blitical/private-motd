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
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.logging.Logger;

/**
 * Typed, path-aware access to one section of a parsed config file. Every error names the file and the full path of
 * the offending key.
 */
public final class ConfigNode {

    private final @NotNull String source;
    private final @NotNull String path;
    private final @NotNull Map<String, Object> values;
    private final @NotNull Logger logger;

    private ConfigNode(@NotNull String source, @NotNull String path, @NotNull Map<?, ?> values,
            @NotNull Logger logger) {
        this.source = source;
        this.path = path;
        this.values = stringKeys(values);
        this.logger = logger;
    }

    public static @NotNull ConfigNode root(@NotNull String source, @NotNull Map<?, ?> values, @NotNull Logger logger) {
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(values, "values");
        Objects.requireNonNull(logger, "logger");
        return new ConfigNode(source, "", values, logger);
    }

    public @NotNull String source() {
        return source;
    }

    public boolean has(@NotNull String key) {
        return values.get(key) != null;
    }

    public @NotNull String string(@NotNull String key) throws ConfigException {
        String text = optionalString(key);
        if (text == null) {
            throw error(key, "is required");
        }
        return text;
    }

    public @NotNull String string(@NotNull String key, @NotNull String fallback) throws ConfigException {
        String text = optionalString(key);
        return text == null ? fallback : text;
    }

    public @Nullable String optionalString(@NotNull String key) throws ConfigException {
        return asString(key, values.get(key));
    }

    /**
     * Reads text that may also be written as a list of lines, which are joined with line breaks.
     */
    public @Nullable String optionalLines(@NotNull String key) throws ConfigException {
        if (values.get(key) instanceof List) {
            List<String> lines = optionalStringList(key);
            return lines == null ? null : String.join("\n", lines);
        }
        return optionalString(key);
    }

    public int integer(@NotNull String key) throws ConfigException {
        if (!has(key)) {
            throw error(key, "is required");
        }
        return integer(key, 0, Integer.MIN_VALUE, Integer.MAX_VALUE);
    }

    public int integer(@NotNull String key, int fallback, int min, int max) throws ConfigException {
        Object raw = values.get(key);
        if (raw == null) {
            return fallback;
        }
        if (!(raw instanceof Integer || raw instanceof Long || raw instanceof Short || raw instanceof Byte)) {
            throw error(key, "must be a whole number, not \"" + raw + '"');
        }

        long number = ((Number) raw).longValue();
        if (number < min || number > max) {
            throw error(key, "must be between " + min + " and " + max + ", not " + number);
        }
        return (int) number;
    }

    public boolean bool(@NotNull String key, boolean fallback) throws ConfigException {
        Object raw = values.get(key);
        if (raw == null) {
            return fallback;
        }
        if (!(raw instanceof Boolean)) {
            throw error(key, "must be true or false, not \"" + raw + '"');
        }
        return (Boolean) raw;
    }

    public <E extends Enum<E>> @NotNull E enumValue(@NotNull String key, @NotNull Class<E> type, @NotNull E fallback)
            throws ConfigException {
        E constant = optionalEnum(key, type);
        return constant == null ? fallback : constant;
    }

    public <E extends Enum<E>> @Nullable E optionalEnum(@NotNull String key, @NotNull Class<E> type)
            throws ConfigException {
        String name = optionalString(key);
        if (name == null) {
            return null;
        }

        for (E constant : type.getEnumConstants()) {
            if (constant.name().equalsIgnoreCase(name.trim())) {
                return constant;
            }
        }
        throw error(key, "must be one of " + Arrays.toString(type.getEnumConstants()) + ", not \"" + name + '"');
    }

    public @Nullable List<Object> optionalList(@NotNull String key) throws ConfigException {
        Object raw = values.get(key);
        if (raw == null) {
            return null;
        }
        if (!(raw instanceof List)) {
            throw error(key, "must be a list");
        }
        return Collections.unmodifiableList(new ArrayList<Object>((List<?>) raw));
    }

    public @Nullable List<String> optionalStringList(@NotNull String key) throws ConfigException {
        List<Object> rawEntries = optionalList(key);
        if (rawEntries == null) {
            return null;
        }

        List<String> entries = new ArrayList<>(rawEntries.size());
        for (int index = 0; index < rawEntries.size(); index++) {
            String entry = asString(key + '[' + index + ']', rawEntries.get(index));
            entries.add(entry == null ? "" : entry);
        }
        return Collections.unmodifiableList(entries);
    }

    public @NotNull List<String> stringList(@NotNull String key) throws ConfigException {
        List<String> entries = optionalStringList(key);
        return entries == null ? Collections.<String>emptyList() : entries;
    }

    /**
     * Returns the named section, or an empty one when it is missing, so every key inside falls back to its default.
     */
    public @NotNull ConfigNode section(@NotNull String key) throws ConfigException {
        Object raw = values.get(key);
        if (raw == null) {
            return new ConfigNode(source, path(key), Collections.emptyMap(), logger);
        }
        if (!(raw instanceof Map)) {
            throw error(key, "must be a section");
        }
        return new ConfigNode(source, path(key), (Map<?, ?>) raw, logger);
    }

    public @NotNull ConfigNode listEntry(@NotNull String key, int index, @NotNull Map<?, ?> entry) {
        return new ConfigNode(source, path(key) + '[' + index + ']', entry, logger);
    }

    /**
     * Logs a warning for every key not in {@code knownKeys}, which usually means a typo.
     */
    public void warnUnknownKeys(@NotNull String... knownKeys) {
        Set<String> known = new HashSet<>(Arrays.asList(knownKeys));
        for (String key : values.keySet()) {
            if (!known.contains(key)) {
                logger.warning(source + ": unknown setting '" + path(key) + "' is ignored");
            }
        }
    }

    public void warn(@NotNull String key, @NotNull String message) {
        logger.warning(source + " at '" + path(key) + "': " + message);
    }

    public @NotNull ConfigException error(@NotNull String key, @NotNull String message) {
        return new ConfigException(source, path(key), message);
    }

    private @NotNull String path(@NotNull String key) {
        if (key.isEmpty()) {
            return path;
        }
        return path.isEmpty() ? key : path + '.' + key;
    }

    private @Nullable String asString(@NotNull String key, @Nullable Object raw) throws ConfigException {
        if (raw == null) {
            return null;
        }
        if (raw instanceof String) {
            return (String) raw;
        }
        // Unquoted YAML such as `password: 1234` arrives as a number.
        if (raw instanceof Number || raw instanceof Boolean) {
            return String.valueOf(raw);
        }
        throw error(key, "must be text");
    }

    private static @NotNull Map<String, Object> stringKeys(@NotNull Map<?, ?> raw) {
        Map<String, Object> copy = new LinkedHashMap<>();
        for (Map.Entry<?, ?> entry : raw.entrySet()) {
            copy.put(String.valueOf(entry.getKey()), entry.getValue());
        }
        return Collections.unmodifiableMap(copy);
    }
}
