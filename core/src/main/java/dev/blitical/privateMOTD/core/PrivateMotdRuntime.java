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

package dev.blitical.privateMOTD.core;

import dev.blitical.privateMOTD.core.address.KnownAddressRegistry;
import dev.blitical.privateMOTD.core.condition.ProfileSchedule;
import dev.blitical.privateMOTD.core.config.ConfigFileReader;
import dev.blitical.privateMOTD.core.config.ConfigurationLoader;
import dev.blitical.privateMOTD.core.config.ConfigurationManager;
import dev.blitical.privateMOTD.core.config.ProfileSelector;
import dev.blitical.privateMOTD.core.login.LoginFilter;
import dev.blitical.privateMOTD.core.login.MojangUsernameLookup;
import dev.blitical.privateMOTD.core.message.MessageFormatter;
import dev.blitical.privateMOTD.core.ping.PingPlanner;
import dev.blitical.privateMOTD.core.player.PlayerDirectory;
import dev.blitical.privateMOTD.core.player.PlayerSessions;
import dev.blitical.privateMOTD.core.storage.ServerIdentity;
import dev.blitical.privateMOTD.core.storage.Storage;
import dev.blitical.privateMOTD.core.storage.StorageException;
import dev.blitical.privateMOTD.core.storage.StorageSetup;
import dev.blitical.privateMOTD.core.storage.StorageSynchronizer;
import dev.blitical.privateMOTD.core.text.TextRenderer;
import dev.blitical.privateMOTD.core.trust.ServerAccess;
import dev.blitical.privateMOTD.core.trust.TrustEvaluator;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.nio.file.Path;
import java.util.Objects;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;
import java.util.function.LongSupplier;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Starts every core service in order and stops them again, so each platform only adds its own listeners and
 * commands on top.
 */
public final class PrivateMotdRuntime implements AutoCloseable {

    private static final long STORAGE_SHUTDOWN_SECONDS = 10;
    private static final long STORAGE_SYNC_SECONDS = 5;
    private static final LongSupplier CLOCK = System::currentTimeMillis;

    private final @NotNull Logger logger;
    private final @NotNull ExecutorService storageExecutor;
    private final @NotNull Storage storage;
    private final @NotNull MojangUsernameLookup usernameLookup;
    private final @NotNull PrivateMotdServices services;
    private final @NotNull PlayerSessions sessions;

    private PrivateMotdRuntime(@NotNull Logger logger, @NotNull ExecutorService storageExecutor,
            @NotNull Storage storage, @NotNull MojangUsernameLookup usernameLookup,
            @NotNull PrivateMotdServices services, @NotNull PlayerSessions sessions) {
        this.logger = logger;
        this.storageExecutor = storageExecutor;
        this.storage = storage;
        this.usernameLookup = usernameLookup;
        this.services = services;
        this.sessions = sessions;
    }

    /**
     * @param sqliteAvailable whether the platform bundles an SQLite driver
     * @param hexColors whether the platform understands hex colors in {@code §} strings
     */
    public static @NotNull PrivateMotdRuntime start(@NotNull Path dataFolder, @NotNull ConfigFileReader reader,
            @NotNull Logger logger, @NotNull String pluginVersion, boolean sqliteAvailable, boolean hexColors) {
        Objects.requireNonNull(dataFolder, "dataFolder");
        Objects.requireNonNull(logger, "logger");
        ScheduledExecutorService executor = Executors.newSingleThreadScheduledExecutor(task -> {
            Thread thread = new Thread(task, "PrivateMOTD Storage");
            thread.setDaemon(true);
            return thread;
        });

        ConfigurationManager configuration = new ConfigurationManager(
                new ConfigurationLoader(dataFolder, reader, logger), logger);
        configuration.load(null);

        Storage storage = StorageSetup.open(configuration.settings().storage(), dataFolder, logger, sqliteAvailable);
        String serverName = storage.shared()
                ? serverName(configuration.settings().storage().serverName(), dataFolder, logger)
                : null;
        ProfileSelector profiles =
                new ProfileSelector(configuration, storage.pluginState(), serverName, executor, logger);
        profiles.restore();

        KnownAddressRegistry knownAddresses = new KnownAddressRegistry(storage.knownAddresses(), executor, logger);
        PlayerDirectory players = new PlayerDirectory(storage.players(), executor, logger);
        loadRecords(knownAddresses, players, logger);
        executor.scheduleWithFixedDelay(
                new StorageSynchronizer(storage.shared(), knownAddresses, players, profiles, logger),
                STORAGE_SYNC_SECONDS, STORAGE_SYNC_SECONDS, TimeUnit.SECONDS);

        ServerAccess serverAccess = new ServerAccess();
        TrustEvaluator trust = new TrustEvaluator(configuration, players, knownAddresses, serverAccess, CLOCK);
        TextRenderer renderer = new TextRenderer(hexColors);
        ProfileSchedule schedule = new ProfileSchedule(configuration, serverAccess, CLOCK);
        MojangUsernameLookup lookup = new MojangUsernameLookup(configuration, pluginVersion, logger, CLOCK);
        PrivateMotdServices services = PrivateMotdServices.builder()
                .configuration(configuration)
                .profiles(profiles)
                .messages(new MessageFormatter(renderer))
                .storage(storage)
                .knownAddresses(knownAddresses)
                .players(players)
                .serverAccess(serverAccess)
                .trust(trust)
                .schedule(schedule)
                .pings(new PingPlanner(configuration, trust, schedule, renderer))
                .logins(new LoginFilter(configuration, trust, serverAccess, players, lookup))
                .build();
        PlayerSessions sessions = new PlayerSessions(players, knownAddresses, CLOCK);
        return new PrivateMotdRuntime(logger, executor, storage, lookup, services, sessions);
    }

    public @NotNull PrivateMotdServices services() {
        return services;
    }

    public @NotNull PlayerSessions sessions() {
        return sessions;
    }

    /**
     * Saves the playtime of everyone online, waits for pending writes and closes the storage.
     */
    @Override
    public void close() {
        sessions.flushPlaytime();
        usernameLookup.close();

        storageExecutor.shutdown();
        try {
            if (!storageExecutor.awaitTermination(STORAGE_SHUTDOWN_SECONDS, TimeUnit.SECONDS)) {
                storageExecutor.shutdownNow();
                logger.warning("Pending storage writes were dropped on shutdown");
            }
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
        }
        storage.close();
    }

    private static @Nullable String serverName(@NotNull String configured, @NotNull Path dataFolder,
            @NotNull Logger logger) {
        if (!configured.isEmpty()) {
            return configured;
        }
        try {
            return ServerIdentity.loadOrCreate(dataFolder);
        } catch (StorageException exception) {
            logger.log(Level.WARNING, "Every server without a storage.server_name now shares its active profile",
                    exception);
            return null;
        }
    }

    private static void loadRecords(@NotNull KnownAddressRegistry knownAddresses, @NotNull PlayerDirectory players,
            @NotNull Logger logger) {
        try {
            knownAddresses.load();
            players.load();
        } catch (StorageException exception) {
            // Failing closed: without records nobody is trusted, which hides the MOTD rather than exposing it.
            logger.log(Level.SEVERE, "Could not load player records; only trusted addresses see the MOTD", exception);
        }
    }
}
