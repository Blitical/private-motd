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

package dev.blitical.privateMOTD.core.player;

import dev.blitical.privateMOTD.core.storage.StorageException;
import org.jetbrains.annotations.NotNull;

import java.util.Collection;

/**
 * Durable storage for player records. Calls block, so callers keep them off the server and network threads.
 */
public interface PlayerRepository {

    void initialize() throws StorageException;

    @NotNull Collection<PlayerRecord> loadAll() throws StorageException;

    /**
     * @return the records that may have changed since the previous load, by this server or another one
     */
    @NotNull Collection<PlayerRecord> loadChanged() throws StorageException;

    void save(@NotNull Collection<PlayerChange> changes) throws StorageException;
}
