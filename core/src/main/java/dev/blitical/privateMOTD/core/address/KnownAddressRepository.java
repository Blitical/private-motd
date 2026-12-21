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

package dev.blitical.privateMOTD.core.address;

import dev.blitical.privateMOTD.core.storage.StorageException;
import org.jetbrains.annotations.NotNull;

import java.util.Collection;
import java.util.UUID;

/**
 * Durable storage for known addresses. Calls block, so callers keep them off the server and network threads.
 */
public interface KnownAddressRepository {

    void initialize() throws StorageException;

    @NotNull Collection<KnownAddress> loadAll() throws StorageException;

    /**
     * @return the addresses that may have changed since the previous load, by this server or another one
     */
    @NotNull Collection<KnownAddress> loadChanged() throws StorageException;

    void save(@NotNull Collection<KnownAddress> knownAddresses) throws StorageException;

    void deleteByPlayer(@NotNull UUID playerId) throws StorageException;

    /**
     * Deletes every address last used before {@code cutoffMillis}.
     */
    void deleteOlderThan(long cutoffMillis) throws StorageException;
}
