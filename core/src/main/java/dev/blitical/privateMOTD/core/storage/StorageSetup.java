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

import dev.blitical.privateMOTD.core.config.settings.StorageSettings;
import dev.blitical.privateMOTD.core.config.settings.StorageType;
import dev.blitical.privateMOTD.core.storage.file.FileStorage;
import dev.blitical.privateMOTD.core.storage.jdbc.JdbcStorage;
import org.jetbrains.annotations.NotNull;

import java.nio.file.Path;
import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Opens the configured storage, falling back to SQLite and then to plain files when a database cannot be used.
 */
public final class StorageSetup {

    private StorageSetup() {
    }

    /**
     * @param sqliteAvailable whether the platform bundles an SQLite driver; proxies do not
     */
    public static @NotNull Storage open(@NotNull StorageSettings settings, @NotNull Path dataFolder,
            @NotNull Logger logger, boolean sqliteAvailable) {
        Objects.requireNonNull(settings, "settings");
        Objects.requireNonNull(dataFolder, "dataFolder");
        Objects.requireNonNull(logger, "logger");

        boolean wantsSqlite = settings.type() == StorageType.SQLITE;
        if (!wantsSqlite || sqliteAvailable) {
            try {
                return initialized(JdbcStorage.create(settings, dataFolder, logger));
            } catch (IllegalStateException | StorageException exception) {
                logger.log(Level.SEVERE, "Could not use " + settings.type() + " storage", exception);
            }
        }

        if (!wantsSqlite && sqliteAvailable) {
            try {
                Storage storage = initialized(JdbcStorage.sqlite(dataFolder, logger));
                logger.warning("Using SQLite storage instead");
                return storage;
            } catch (IllegalStateException | StorageException exception) {
                logger.log(Level.SEVERE, "Could not use SQLite storage either", exception);
            }
        }

        Storage storage = new FileStorage(dataFolder, logger);
        try {
            storage.initialize();
            if (sqliteAvailable || !wantsSqlite) {
                logger.warning("Saving data in plain files instead");
            }
        } catch (StorageException exception) {
            logger.log(Level.SEVERE, "Could not set up file storage either; nothing is saved until it works", exception);
        }
        return storage;
    }

    private static @NotNull Storage initialized(@NotNull Storage storage) throws StorageException {
        try {
            storage.initialize();
            return storage;
        } catch (StorageException exception) {
            storage.close();
            throw exception;
        }
    }
}
