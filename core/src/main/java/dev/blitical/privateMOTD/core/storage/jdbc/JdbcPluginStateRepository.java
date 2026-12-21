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

import dev.blitical.privateMOTD.core.storage.PluginStateRepository;
import dev.blitical.privateMOTD.core.storage.StorageException;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Collections;
import java.util.Objects;

final class JdbcPluginStateRepository implements PluginStateRepository {

    private static final String TABLE = "privatemotd_state";

    private final @NotNull Database database;
    private final @NotNull String upsert;

    JdbcPluginStateRepository(@NotNull Database database, @NotNull SqlDialect dialect) {
        this.database = Objects.requireNonNull(database, "database");
        this.upsert = Objects.requireNonNull(dialect, "dialect")
                .upsert(TABLE, Collections.singletonList("name"), Collections.singletonList("value"));
    }

    @Override
    public void initialize() throws StorageException {
        try {
            database.query(connection -> {
                try (Statement statement = connection.createStatement()) {
                    statement.executeUpdate("CREATE TABLE IF NOT EXISTS " + TABLE + " ("
                            + "name VARCHAR(64) NOT NULL PRIMARY KEY, "
                            + "value VARCHAR(255) NOT NULL)");
                }
                return null;
            });
        } catch (SQLException exception) {
            throw new StorageException("Could not create the " + TABLE + " table", exception);
        }
    }

    @Override
    public @Nullable String get(@NotNull String name) throws StorageException {
        try {
            return database.query(connection -> read(connection, name));
        } catch (SQLException exception) {
            throw new StorageException("Could not read the stored " + name, exception);
        }
    }

    @Override
    public void set(@NotNull String name, @NotNull String value) throws StorageException {
        try {
            database.update(connection -> {
                try (PreparedStatement statement = connection.prepareStatement(upsert)) {
                    statement.setString(1, name);
                    statement.setString(2, value);
                    statement.executeUpdate();
                }
            });
        } catch (SQLException exception) {
            throw new StorageException("Could not store " + name, exception);
        }
    }

    private static @Nullable String read(@NotNull Connection connection, @NotNull String name) throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(
                "SELECT value FROM " + TABLE + " WHERE name = ?")) {
            statement.setString(1, name);
            try (ResultSet results = statement.executeQuery()) {
                return results.next() ? results.getString("value") : null;
            }
        }
    }
}
