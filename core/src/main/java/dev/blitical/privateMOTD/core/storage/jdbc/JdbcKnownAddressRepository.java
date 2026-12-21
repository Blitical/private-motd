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

import dev.blitical.privateMOTD.core.address.KnownAddress;
import dev.blitical.privateMOTD.core.address.KnownAddressRepository;
import dev.blitical.privateMOTD.core.storage.StorageException;
import org.jetbrains.annotations.NotNull;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Collection;
import java.util.Objects;
import java.util.UUID;
import java.util.logging.Logger;

final class JdbcKnownAddressRepository implements KnownAddressRepository {

    private static final String TABLE = "privatemotd_known_addresses";
    private static final String COLUMNS = "address, player_id, last_seen";

    private final @NotNull Database database;
    private final @NotNull ChangeTracker tracker;
    private final @NotNull String insertIfMissing;
    private final @NotNull String updateLastSeen;

    JdbcKnownAddressRepository(@NotNull Database database, @NotNull SqlDialect dialect, @NotNull Logger logger) {
        this.database = Objects.requireNonNull(database, "database");
        Objects.requireNonNull(dialect, "dialect");
        this.tracker = new ChangeTracker(TABLE, COLUMNS, dialect, logger);
        this.insertIfMissing = dialect.insertIfMissing() + TABLE + " (" + COLUMNS + ") VALUES (?, ?, 0)";
        this.updateLastSeen = "UPDATE " + TABLE + " SET last_seen = ?, " + ChangeTracker.COLUMN + " = "
                + dialect.nowMillis() + " WHERE address = ? AND player_id = ? AND last_seen <= ?";
    }

    @Override
    public void initialize() throws StorageException {
        try {
            database.query(connection -> {
                try (Statement statement = connection.createStatement()) {
                    statement.executeUpdate("CREATE TABLE IF NOT EXISTS " + TABLE + " ("
                            + "address VARCHAR(45) NOT NULL, "
                            + "player_id CHAR(36) NOT NULL, "
                            + "last_seen BIGINT NOT NULL, "
                            + "PRIMARY KEY (address, player_id))");
                    tracker.initialize(connection);
                }
                return null;
            });
        } catch (SQLException exception) {
            throw new StorageException("Could not create the " + TABLE + " table", exception);
        }
    }

    @Override
    public @NotNull Collection<KnownAddress> loadAll() throws StorageException {
        try {
            return database.query(connection -> tracker.loadAll(connection, JdbcKnownAddressRepository::read));
        } catch (SQLException exception) {
            throw new StorageException("Could not load the known addresses", exception);
        }
    }

    @Override
    public @NotNull Collection<KnownAddress> loadChanged() throws StorageException {
        try {
            return database.query(connection -> tracker.loadChanged(connection, JdbcKnownAddressRepository::read));
        } catch (SQLException exception) {
            throw new StorageException("Could not load the changed known addresses", exception);
        }
    }

    @Override
    public void save(@NotNull Collection<KnownAddress> knownAddresses) throws StorageException {
        try {
            database.update(connection -> save(connection, knownAddresses));
        } catch (SQLException exception) {
            throw new StorageException("Could not save " + knownAddresses.size() + " known addresses", exception);
        }
    }

    @Override
    public void deleteOlderThan(long cutoffMillis) throws StorageException {
        String delete = "DELETE FROM " + TABLE + " WHERE last_seen < ?";
        try {
            database.update(connection -> {
                try (PreparedStatement statement = connection.prepareStatement(delete)) {
                    statement.setLong(1, cutoffMillis);
                    statement.executeUpdate();
                }
            });
        } catch (SQLException exception) {
            throw new StorageException("Could not delete expired known addresses", exception);
        }
    }

    @Override
    public void deleteByPlayer(@NotNull UUID playerId) throws StorageException {
        String delete = "DELETE FROM " + TABLE + " WHERE player_id = ?";
        try {
            database.update(connection -> {
                try (PreparedStatement statement = connection.prepareStatement(delete)) {
                    statement.setString(1, playerId.toString());
                    statement.executeUpdate();
                }
            });
        } catch (SQLException exception) {
            throw new StorageException("Could not delete the known addresses of " + playerId, exception);
        }
    }

    private void save(@NotNull Connection connection, @NotNull Collection<KnownAddress> knownAddresses)
            throws SQLException {
        try (StatementBatch inserts = new StatementBatch(connection, insertIfMissing);
                StatementBatch updates = new StatementBatch(connection, updateLastSeen)) {
            for (KnownAddress knownAddress : knownAddresses) {
                String playerId = knownAddress.playerId().toString();
                long lastSeenMillis = knownAddress.lastSeenMillis();
                inserts.add(knownAddress.address(), playerId);
                updates.add(lastSeenMillis, knownAddress.address(), playerId, lastSeenMillis);
            }
            inserts.execute();
            updates.execute();
        }
    }

    private static @NotNull KnownAddress read(@NotNull ResultSet results) throws SQLException {
        return new KnownAddress(results.getString("address"), UUID.fromString(results.getString("player_id")),
                results.getLong("last_seen"));
    }
}
