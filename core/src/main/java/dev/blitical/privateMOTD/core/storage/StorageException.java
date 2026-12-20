package dev.blitical.privateMOTD.core.storage;

import org.jetbrains.annotations.NotNull;

public final class StorageException extends Exception {

    private static final long serialVersionUID = 1L;

    public StorageException(@NotNull String message, @NotNull Throwable cause) {
        super(message, cause);
    }
}
