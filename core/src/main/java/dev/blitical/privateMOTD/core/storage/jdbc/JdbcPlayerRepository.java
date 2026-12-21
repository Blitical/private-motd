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

import dev.blitical.privateMOTD.core.player.PlayerRecord;
import dev.blitical.privateMOTD.core.player.PlayerRepository;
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

public final class JdbcPlayerRepository implements PlayerRepository {

    private static final String TABLE = "privatemotd_players";
    private static final List<String> KEY_COLUMNS = Collections.singletonList("player_id");
    private static final List<String> VALUE_COLUMNS = Arrays.asList("name", "first_seen", "last_seen", "playtime",
            "permission_trusted", "manually_trusted", "manually_denied");

    private final @NotNull ConnectionProvider connections;
    private final @NotNull String upsert;

    public JdbcPlayerRepository(@NotNull ConnectionProvider connections, @NotNull SqlDialect dialect) {
        this.connections = Objects.requireNonNull(connections, "connections");
        this.upsert = Objects.requireNonNull(dialect, "dialect").upsert(TABLE, KEY_COLUMNS, VALUE_COLUMNS);
    }

    @Override
    public void initialize() throws StorageException {
        try (Connection connection = connections.open(); Statement statement = connection.createStatement()) {
            statement.executeUpdate("CREATE TABLE IF NOT EXISTS " + TABLE + " ("
                    + "player_id CHAR(36) NOT NULL PRIMARY KEY, "
                    + "name VARCHAR(16) NOT NULL, "
                    + "first_seen BIGINT NOT NULL, "
                    + "last_seen BIGINT NOT NULL, "
                    + "playtime BIGINT NOT NULL, "
                    + "permission_trusted SMALLINT NOT NULL, "
                    + "manually_trusted SMALLINT NOT NULL, "
                    + "manually_denied SMALLINT NOT NULL)");
        } catch (SQLException exception) {
            throw new StorageException("Could not create the " + TABLE + " table", exception);
        }
    }

    @Override
    public @NotNull Collection<PlayerRecord> loadAll() throws StorageException {
        String query = "SELECT player_id, name, first_seen, last_seen, playtime, permission_trusted, "
                + "manually_trusted, manually_denied FROM " + TABLE;
        try (Connection connection = connections.open();
                Statement statement = connection.createStatement();
                ResultSet results = statement.executeQuery(query)) {
            List<PlayerRecord> records = new ArrayList<>();
            while (results.next()) {
                records.add(new PlayerRecord(UUID.fromString(results.getString("player_id")),
                        results.getString("name"), results.getLong("first_seen"), results.getLong("last_seen"),
                        results.getLong("playtime"), results.getInt("permission_trusted") != 0,
                        results.getInt("manually_trusted") != 0, results.getInt("manually_denied") != 0));
            }
            return records;
        } catch (SQLException exception) {
            throw new StorageException("Could not load the player records", exception);
        }
    }

    @Override
    public void save(@NotNull PlayerRecord record) throws StorageException {
        try (Connection connection = connections.open();
                PreparedStatement statement = connection.prepareStatement(upsert)) {
            statement.setString(1, record.id().toString());
            statement.setString(2, record.name());
            statement.setLong(3, record.firstSeenMillis());
            statement.setLong(4, record.lastSeenMillis());
            statement.setLong(5, record.playtimeSeconds());
            statement.setInt(6, record.permissionTrusted() ? 1 : 0);
            statement.setInt(7, record.manuallyTrusted() ? 1 : 0);
            statement.setInt(8, record.manuallyDenied() ? 1 : 0);
            statement.executeUpdate();
        } catch (SQLException exception) {
            throw new StorageException("Could not save the record of " + record.name(), exception);
        }
    }
}
