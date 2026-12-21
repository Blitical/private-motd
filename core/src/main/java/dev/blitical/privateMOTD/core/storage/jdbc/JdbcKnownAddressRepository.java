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

public final class JdbcKnownAddressRepository implements KnownAddressRepository {

    private static final String TABLE = "privatemotd_known_addresses";
    private static final String COLUMNS = "address, player_id, last_seen";

    private final @NotNull ConnectionProvider connections;
    private final @NotNull ChangeTracker tracker;
    private final @NotNull String insertIfMissing;
    private final @NotNull String updateLastSeen;

    public JdbcKnownAddressRepository(@NotNull ConnectionProvider connections, @NotNull SqlDialect dialect) {
        this.connections = Objects.requireNonNull(connections, "connections");
        Objects.requireNonNull(dialect, "dialect");
        this.tracker = new ChangeTracker(TABLE, COLUMNS, dialect);
        this.insertIfMissing = dialect.insertIfMissing() + TABLE + " (" + COLUMNS + ") VALUES (?, ?, 0)";
        this.updateLastSeen = "UPDATE " + TABLE + " SET last_seen = ?, " + ChangeTracker.COLUMN + " = "
                + dialect.nowMillis() + " WHERE address = ? AND player_id = ? AND last_seen <= ?";
    }

    @Override
    public void initialize() throws StorageException {
        try (Connection connection = connections.open(); Statement statement = connection.createStatement()) {
            statement.executeUpdate("CREATE TABLE IF NOT EXISTS " + TABLE + " ("
                    + "address VARCHAR(45) NOT NULL, "
                    + "player_id CHAR(36) NOT NULL, "
                    + "last_seen BIGINT NOT NULL, "
                    + "PRIMARY KEY (address, player_id))");
            tracker.initialize(connection);
        } catch (SQLException exception) {
            throw new StorageException("Could not create the " + TABLE + " table", exception);
        }
    }

    @Override
    public @NotNull Collection<KnownAddress> loadAll() throws StorageException {
        try (Connection connection = connections.open()) {
            return tracker.loadAll(connection, JdbcKnownAddressRepository::read);
        } catch (SQLException exception) {
            throw new StorageException("Could not load the known addresses", exception);
        }
    }

    @Override
    public @NotNull Collection<KnownAddress> loadChanged() throws StorageException {
        try (Connection connection = connections.open()) {
            return tracker.loadChanged(connection, JdbcKnownAddressRepository::read);
        } catch (SQLException exception) {
            throw new StorageException("Could not load the changed known addresses", exception);
        }
    }

    @Override
    public void save(@NotNull Collection<KnownAddress> knownAddresses) throws StorageException {
        try (Connection connection = connections.open();
                PreparedStatement insert = connection.prepareStatement(insertIfMissing);
                PreparedStatement update = connection.prepareStatement(updateLastSeen)) {
            for (KnownAddress knownAddress : knownAddresses) {
                String playerId = knownAddress.playerId().toString();
                insert.setString(1, knownAddress.address());
                insert.setString(2, playerId);
                insert.executeUpdate();

                update.setLong(1, knownAddress.lastSeenMillis());
                update.setString(2, knownAddress.address());
                update.setString(3, playerId);
                update.setLong(4, knownAddress.lastSeenMillis());
                update.executeUpdate();
            }
        } catch (SQLException exception) {
            throw new StorageException("Could not save " + knownAddresses.size() + " known addresses", exception);
        }
    }

    @Override
    public void deleteOlderThan(long cutoffMillis) throws StorageException {
        String delete = "DELETE FROM " + TABLE + " WHERE last_seen < ?";
        try (Connection connection = connections.open();
                PreparedStatement statement = connection.prepareStatement(delete)) {
            statement.setLong(1, cutoffMillis);
            statement.executeUpdate();
        } catch (SQLException exception) {
            throw new StorageException("Could not delete expired known addresses", exception);
        }
    }

    @Override
    public void deleteByPlayer(@NotNull UUID playerId) throws StorageException {
        String delete = "DELETE FROM " + TABLE + " WHERE player_id = ?";
        try (Connection connection = connections.open();
                PreparedStatement statement = connection.prepareStatement(delete)) {
            statement.setString(1, playerId.toString());
            statement.executeUpdate();
        } catch (SQLException exception) {
            throw new StorageException("Could not delete the known addresses of " + playerId, exception);
        }
    }

    private static @NotNull KnownAddress read(@NotNull ResultSet results) throws SQLException {
        return new KnownAddress(results.getString("address"), UUID.fromString(results.getString("player_id")),
                results.getLong("last_seen"));
    }
}
