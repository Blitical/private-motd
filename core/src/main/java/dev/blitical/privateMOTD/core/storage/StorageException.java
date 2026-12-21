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

package dev.blitical.privateMOTD.core.storage;

import org.jetbrains.annotations.NotNull;

public final class StorageException extends Exception {

    private static final long serialVersionUID = 1L;

    public StorageException(@NotNull String message, @NotNull Throwable cause) {
        super(message, cause);
    }
}
