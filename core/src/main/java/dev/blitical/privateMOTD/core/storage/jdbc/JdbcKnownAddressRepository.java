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
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public final class JdbcKnownAddressRepository implements KnownAddressRepository {

    private static final String TABLE = "privatemotd_known_addresses";
    private static final List<String> KEY_COLUMNS = Arrays.asList("address", "player_id");
    private static final List<String> VALUE_COLUMNS = Collections.singletonList("last_seen");

    private final @NotNull ConnectionProvider connections;
    private final @NotNull String upsert;

    public JdbcKnownAddressRepository(@NotNull ConnectionProvider connections, @NotNull SqlDialect dialect) {
        this.connections = Objects.requireNonNull(connections, "connections");
        this.upsert = Objects.requireNonNull(dialect, "dialect").upsert(TABLE, KEY_COLUMNS, VALUE_COLUMNS);
    }

    @Override
    public void initialize() throws StorageException {
        try (Connection connection = connections.open(); Statement statement = connection.createStatement()) {
            statement.executeUpdate("CREATE TABLE IF NOT EXISTS " + TABLE + " ("
                    + "address VARCHAR(45) NOT NULL, "
                    + "player_id CHAR(36) NOT NULL, "
                    + "last_seen BIGINT NOT NULL, "
                    + "PRIMARY KEY (address, player_id))");
        } catch (SQLException exception) {
            throw new StorageException("Could not create the " + TABLE + " table", exception);
        }
    }

    @Override
    public @NotNull Collection<KnownAddress> loadAll() throws StorageException {
        String query = "SELECT address, player_id, last_seen FROM " + TABLE;
        try (Connection connection = connections.open();
                Statement statement = connection.createStatement();
                ResultSet results = statement.executeQuery(query)) {
            List<KnownAddress> knownAddresses = new ArrayList<>();
            while (results.next()) {
                String address = results.getString("address");
                UUID playerId = UUID.fromString(results.getString("player_id"));
                knownAddresses.add(new KnownAddress(address, playerId, results.getLong("last_seen")));
            }
            return knownAddresses;
        } catch (SQLException exception) {
            throw new StorageException("Could not load the known addresses", exception);
        }
    }

    @Override
    public void save(@NotNull KnownAddress knownAddress) throws StorageException {
        try (Connection connection = connections.open();
                PreparedStatement statement = connection.prepareStatement(upsert)) {
            statement.setString(1, knownAddress.address());
            statement.setString(2, knownAddress.playerId().toString());
            statement.setLong(3, knownAddress.lastSeenMillis());
            statement.executeUpdate();
        } catch (SQLException exception) {
            throw new StorageException("Could not save " + knownAddress, exception);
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
}
