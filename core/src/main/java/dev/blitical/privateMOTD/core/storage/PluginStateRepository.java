package dev.blitical.privateMOTD.core.storage;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Small named values the plugin keeps between restarts, such as the active profile. Calls block.
 */
public interface PluginStateRepository {

    void initialize() throws StorageException;

    @Nullable String get(@NotNull String name) throws StorageException;

    void set(@NotNull String name, @NotNull String value) throws StorageException;
}
