package dev.blitical.privateMOTD;

import dev.blitical.privateMOTD.core.config.settings.StorageSettings;
import dev.blitical.privateMOTD.core.storage.Storage;
import dev.blitical.privateMOTD.core.storage.StorageException;
import dev.blitical.privateMOTD.core.storage.jdbc.JdbcStorage;
import org.jetbrains.annotations.NotNull;

import java.nio.file.Path;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Opens the configured storage, falling back to SQLite when the configured database cannot be used.
 */
final class StorageSetup {

    private StorageSetup() {
    }

    static @NotNull Storage open(@NotNull StorageSettings settings, @NotNull Path dataFolder,
            @NotNull Logger logger) {
        Storage storage;
        try {
            storage = JdbcStorage.create(settings, dataFolder);
            storage.initialize();
            return storage;
        } catch (IllegalStateException | StorageException exception) {
            logger.log(Level.SEVERE, "Could not use " + settings.type() + " storage, so SQLite is used instead",
                    exception);
        }

        storage = JdbcStorage.sqlite(dataFolder);
        try {
            storage.initialize();
        } catch (StorageException exception) {
            logger.log(Level.SEVERE, "Could not set up SQLite storage either; nothing will be saved", exception);
        }
        return storage;
    }
}
