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

    void save(@NotNull KnownAddress knownAddress) throws StorageException;

    void deleteByPlayer(@NotNull UUID playerId) throws StorageException;
}
