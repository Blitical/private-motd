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

package dev.blitical.privateMOTD.core.storage.jdbc;

import dev.blitical.privateMOTD.core.address.KnownAddressRepository;
import dev.blitical.privateMOTD.core.config.settings.MySqlSettings;
import dev.blitical.privateMOTD.core.config.settings.StorageSettings;
import dev.blitical.privateMOTD.core.config.settings.StorageType;
import dev.blitical.privateMOTD.core.player.PlayerRepository;
import dev.blitical.privateMOTD.core.storage.PluginStateRepository;
import dev.blitical.privateMOTD.core.storage.Storage;
import org.jetbrains.annotations.NotNull;

import java.nio.file.Path;
import java.util.Objects;
import java.util.logging.Logger;

public final class JdbcStorage implements Storage {

    private static final String SQLITE_FILE = "privatemotd.db";

    private final @NotNull String name;
    private final boolean shared;
    private final @NotNull Database database;
    private final @NotNull KnownAddressRepository knownAddresses;
    private final @NotNull PluginStateRepository pluginState;
    private final @NotNull PlayerRepository players;

    private JdbcStorage(@NotNull String name, boolean shared, @NotNull ConnectionProvider connections,
            @NotNull SqlDialect dialect, @NotNull Logger logger) {
        this.name = name;
        this.shared = shared;
        this.database = new Database(connections);
        this.knownAddresses = new JdbcKnownAddressRepository(database, dialect, logger);
        this.pluginState = new JdbcPluginStateRepository(database, dialect);
        this.players = new JdbcPlayerRepository(database, dialect, logger);
    }

    /**
     * @throws IllegalStateException when the server bundles no SQLite driver for {@link StorageType#SQLITE}
     */
    public static @NotNull JdbcStorage create(@NotNull StorageSettings settings, @NotNull Path dataFolder,
            @NotNull Logger logger) {
        Objects.requireNonNull(settings, "settings");
        Objects.requireNonNull(dataFolder, "dataFolder");

        switch (settings.type()) {
            case SQLITE:
                return sqlite(dataFolder, logger);
            case MYSQL:
                return new JdbcStorage("MySQL", true, mysqlConnections(remoteSettings(settings)), SqlDialect.MYSQL,
                        logger);
            case MARIADB:
                return new JdbcStorage("MariaDB", true, new MariaDbConnectionProvider(remoteSettings(settings)),
                        SqlDialect.MYSQL, logger);
            default:
                throw new IllegalStateException("Unsupported storage type " + settings.type());
        }
    }

    public static @NotNull JdbcStorage sqlite(@NotNull Path dataFolder, @NotNull Logger logger) {
        Objects.requireNonNull(dataFolder, "dataFolder");
        DriverManagerConnectionProvider connections =
                DriverManagerConnectionProvider.sqlite(dataFolder.resolve(SQLITE_FILE).toFile());
        return new JdbcStorage("SQLite", false, connections, SqlDialect.SQLITE, logger);
    }

    @Override
    public @NotNull String name() {
        return name;
    }

    @Override
    public boolean shared() {
        return shared;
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
    public void close() {
        database.close();
    }

    private static @NotNull ConnectionProvider mysqlConnections(@NotNull MySqlSettings settings) {
        try {
            return DriverManagerConnectionProvider.mysql(settings);
        } catch (IllegalStateException exception) {
            return new MariaDbConnectionProvider(settings);
        }
    }

    private static @NotNull MySqlSettings remoteSettings(@NotNull StorageSettings settings) {
        return Objects.requireNonNull(settings.mysql(), "mysql");
    }
}
