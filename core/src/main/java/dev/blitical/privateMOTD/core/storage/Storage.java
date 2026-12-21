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

import dev.blitical.privateMOTD.core.address.KnownAddressRepository;
import dev.blitical.privateMOTD.core.player.PlayerRepository;
import org.jetbrains.annotations.NotNull;

/**
 * Every repository of one storage backend.
 */
public interface Storage {

    @NotNull String name();

    @NotNull KnownAddressRepository knownAddresses();

    @NotNull PluginStateRepository pluginState();

    @NotNull PlayerRepository players();

    /**
     * @return whether other servers may use the same storage, so records change without this server
     */
    default boolean shared() {
        return false;
    }

    /**
     * Creates every table that does not exist yet. Blocks, so call it off the server thread or during startup.
     */
    default void initialize() throws StorageException {
        pluginState().initialize();
        knownAddresses().initialize();
        players().initialize();
    }

    /**
     * Saves anything still pending and releases the storage. Call it after the last write was submitted.
     */
    default void close() {
    }
}
