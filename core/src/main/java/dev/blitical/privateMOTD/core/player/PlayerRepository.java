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

    void save(@NotNull PlayerRecord record) throws StorageException;
}
