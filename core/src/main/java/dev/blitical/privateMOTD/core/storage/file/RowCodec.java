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

package dev.blitical.privateMOTD.core.storage.file;

import org.jetbrains.annotations.NotNull;

/**
 * Turns one stored value into the fields of a line in a {@link FileTable}, and back.
 */
interface RowCodec<V> {

    @NotNull String key(@NotNull V value);

    @NotNull String[] encode(@NotNull V value);

    /**
     * @throws IllegalArgumentException when the fields do not describe a value
     */
    @NotNull V decode(@NotNull String[] fields);
}
