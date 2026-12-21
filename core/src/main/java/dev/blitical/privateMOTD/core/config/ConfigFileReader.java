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

import java.util.Map;

/**
 * Parses one YAML document into nested {@link Map}s, {@link java.util.List}s and scalars. Implemented per server
 * platform so the core never depends on a particular YAML library version.
 */
@FunctionalInterface
public interface ConfigFileReader {

    @NotNull Map<String, Object> read(@NotNull String content, @NotNull String sourceName) throws ConfigException;
}
