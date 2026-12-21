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

import dev.blitical.privateMOTD.core.address.KnownAddress;
import dev.blitical.privateMOTD.core.address.KnownAddressRepository;
import dev.blitical.privateMOTD.core.player.PlayerRecord;
import dev.blitical.privateMOTD.core.player.PlayerRepository;
import dev.blitical.privateMOTD.core.storage.PluginStateRepository;
import dev.blitical.privateMOTD.core.storage.Storage;
import dev.blitical.privateMOTD.core.storage.StorageException;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Storage in plain files, for platforms without a database driver such as Velocity, and as the last fallback
 * everywhere else. Everything lives in memory; changed files are rewritten every few seconds and on close.
 */
public final class FileStorage implements Storage {

    private static final String DIRECTORY = "data";
    private static final long FLUSH_SECONDS = 5;

    private final @NotNull Path directory;
    private final @NotNull Logger logger;
    private final @NotNull FileTable<String[]> stateTable;
    private final @NotNull FileTable<KnownAddress> addressTable;
    private final @NotNull FileTable<PlayerRecord> playerTable;
    private final @NotNull PluginStateRepository pluginState;
    private final @NotNull KnownAddressRepository knownAddresses;
    private final @NotNull PlayerRepository players;
    private @Nullable ScheduledExecutorService flusher;
    private volatile boolean flushFailing;

    public FileStorage(@NotNull Path dataFolder, @NotNull Logger logger) {
        this.directory = Objects.requireNonNull(dataFolder, "dataFolder").resolve(DIRECTORY);
        this.logger = Objects.requireNonNull(logger, "logger");
        this.stateTable = new FileTable<>(directory.resolve("state.tsv"), new FilePluginStateRepository.Codec(),
                logger);
        this.addressTable = new FileTable<>(directory.resolve("known-addresses.tsv"),
                new FileKnownAddressRepository.Codec(), logger);
        this.playerTable = new FileTable<>(directory.resolve("players.tsv"), new FilePlayerRepository.Codec(),
                logger);
        this.pluginState = new FilePluginStateRepository(stateTable);
        this.knownAddresses = new FileKnownAddressRepository(addressTable);
        this.players = new FilePlayerRepository(playerTable);
    }

    @Override
    public @NotNull String name() {
        return "Files";
    }

    @Override
    public @NotNull KnownAddressRepository knownAddresses() {
        return knownAddresses;
    }

    @Override
    public @NotNull PluginStateRepository pluginState() {
        return pluginState;
    }

    @Override
    public @NotNull PlayerRepository players() {
        return players;
    }

    @Override
    public synchronized void initialize() throws StorageException {
        if (flusher == null) {
            ScheduledExecutorService scheduler = Executors.newSingleThreadScheduledExecutor(task -> {
                Thread thread = new Thread(task, "PrivateMOTD File Storage");
                thread.setDaemon(true);
                return thread;
            });
            scheduler.scheduleWithFixedDelay(this::flushQuietly, FLUSH_SECONDS, FLUSH_SECONDS, TimeUnit.SECONDS);
            flusher = scheduler;
        }

        try {
            Files.createDirectories(directory);
        } catch (IOException exception) {
            throw new StorageException("Could not create " + directory, exception);
        }
    }

    @Override
    public synchronized void close() {
        ScheduledExecutorService scheduler = flusher;
        flusher = null;
        if (scheduler != null) {
            scheduler.shutdown();
        }
        flushQuietly();
    }

    private void flushQuietly() {
        boolean failed = false;
        for (FileTable<?> table : tables()) {
            try {
                table.flush();
            } catch (StorageException exception) {
                logger.log(flushFailing ? Level.FINE : Level.WARNING,
                        exception.getMessage() + "; retrying every few seconds", exception);
                failed = true;
            }
        }
        flushFailing = failed;
    }

    private @NotNull List<FileTable<?>> tables() {
        return Arrays.<FileTable<?>>asList(stateTable, addressTable, playerTable);
    }
}
