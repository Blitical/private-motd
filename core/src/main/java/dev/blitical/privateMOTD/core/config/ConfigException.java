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

public final class ConfigException extends Exception {

    private static final long serialVersionUID = 1L;

    public ConfigException(@NotNull String source, @NotNull String path, @NotNull String message) {
        super(source + (path.isEmpty() ? "" : " at '" + path + "'") + ": " + message);
    }

    public ConfigException(@NotNull String message, @Nullable Throwable cause) {
        super(message, cause);
    }
}
