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
