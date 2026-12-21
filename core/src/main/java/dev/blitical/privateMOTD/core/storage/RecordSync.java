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

import java.util.Objects;
import java.util.concurrent.Executor;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Moves one kind of record between memory and the storage, always on {@code executor}, which must be
 * single-threaded. Changes that could not be saved are tried again at the next synchronization.
 */
public final class RecordSync {

    private final @NotNull String description;
    private final @NotNull Records records;
    private final @NotNull Executor executor;
    private final @NotNull Logger logger;
    private final @NotNull AtomicBoolean saveQueued = new AtomicBoolean();
    private boolean failing;

    /**
     * @param description what the records are, for log messages, such as "player records"
     */
    public RecordSync(@NotNull String description, @NotNull Records records, @NotNull Executor executor,
            @NotNull Logger logger) {
        this.description = Objects.requireNonNull(description, "description");
        this.records = Objects.requireNonNull(records, "records");
        this.executor = Objects.requireNonNull(executor, "executor");
        this.logger = Objects.requireNonNull(logger, "logger");
    }

    /**
     * Saves soon. Changes made before the save starts share it.
     */
    public void requestSave() {
        if (saveQueued.compareAndSet(false, true)) {
            executor.execute(() -> {
                saveQueued.set(false);
                run(records::save);
            });
        }
    }

    /**
     * Saves what is still pending and, with {@code shared} storage, picks up what other servers changed. Blocks, so
     * only call it on the executor.
     */
    public void synchronize(boolean shared) {
        run(() -> {
            records.save();
            if (shared) {
                records.refresh();
            }
        });
    }

    private void run(@NotNull StorageTask task) {
        try {
            task.run();
            if (failing) {
                failing = false;
                logger.info("The " + description + " are being saved again");
            }
        } catch (StorageException | RuntimeException exception) {
            logger.log(failing ? Level.FINE : Level.WARNING, "Could not synchronize the " + description
                    + " with the storage; retrying every few seconds", exception);
            failing = true;
        }
    }

    /**
     * The records in memory. Only called on the executor.
     */
    public interface Records {

        void save() throws StorageException;

        void refresh() throws StorageException;
    }

    @FunctionalInterface
    private interface StorageTask {

        void run() throws StorageException;
    }
}
