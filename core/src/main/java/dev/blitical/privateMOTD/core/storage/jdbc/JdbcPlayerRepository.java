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

import dev.blitical.privateMOTD.core.player.PlayerChange;
import dev.blitical.privateMOTD.core.player.PlayerRecord;
import dev.blitical.privateMOTD.core.player.PlayerRepository;
import dev.blitical.privateMOTD.core.storage.StorageException;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.Collection;
import java.util.Objects;
import java.util.UUID;

public final class JdbcPlayerRepository implements PlayerRepository {

    private static final String TABLE = "privatemotd_players";
    private static final String COLUMNS =
            "player_id, name, first_seen, last_seen, playtime, permission_trusted, manually_trusted, manually_denied";
    private static final int MAX_NAME_LENGTH = 16;

    private final @NotNull ConnectionProvider connections;
    private final @NotNull ChangeTracker tracker;
    private final @NotNull String insertIfMissing;
    private final @NotNull String updateJoin;
    private final @NotNull String addPlaytime;
    private final @NotNull String updatePermissionTrusted;
    private final @NotNull String updateManuallyTrusted;
    private final @NotNull String updateManuallyDenied;

    public JdbcPlayerRepository(@NotNull ConnectionProvider connections, @NotNull SqlDialect dialect) {
        this.connections = Objects.requireNonNull(connections, "connections");
        Objects.requireNonNull(dialect, "dialect");
        this.tracker = new ChangeTracker(TABLE, COLUMNS, dialect);
        this.insertIfMissing = dialect.insertIfMissing() + TABLE + " (" + COLUMNS
                + ") VALUES (?, ?, ?, ?, 0, 0, 0, 0)";
        this.updateJoin = update(dialect, "name = ?, last_seen = ?");
        this.addPlaytime = update(dialect, "playtime = playtime + ?");
        this.updatePermissionTrusted = update(dialect, "permission_trusted = ?");
        this.updateManuallyTrusted = update(dialect, "manually_trusted = ?");
        this.updateManuallyDenied = update(dialect, "manually_denied = ?");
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
            tracker.initialize(connection);
        } catch (SQLException exception) {
            throw new StorageException("Could not create the " + TABLE + " table", exception);
        }
    }

    @Override
    public @NotNull Collection<PlayerRecord> loadAll() throws StorageException {
        try (Connection connection = connections.open()) {
            return tracker.loadAll(connection, JdbcPlayerRepository::read);
        } catch (SQLException exception) {
            throw new StorageException("Could not load the player records", exception);
        }
    }

    @Override
    public @NotNull Collection<PlayerRecord> loadChanged() throws StorageException {
        try (Connection connection = connections.open()) {
            return tracker.loadChanged(connection, JdbcPlayerRepository::read);
        } catch (SQLException exception) {
            throw new StorageException("Could not load the changed player records", exception);
        }
    }

    @Override
    public void save(@NotNull Collection<PlayerChange> changes) throws StorageException {
        try (Connection connection = connections.open()) {
            for (PlayerChange change : changes) {
                save(connection, change);
            }
        } catch (SQLException exception) {
            throw new StorageException("Could not save " + changes.size() + " player records", exception);
        }
    }

    private void save(@NotNull Connection connection, @NotNull PlayerChange change) throws SQLException {
        String playerId = change.playerId().toString();
        String joinedName = change.joinedName();
        if (joinedName != null) {
            String name = joinedName.length() > MAX_NAME_LENGTH ? joinedName.substring(0, MAX_NAME_LENGTH) : joinedName;
            execute(connection, insertIfMissing, playerId, name, change.joinedMillis(), change.joinedMillis());
            execute(connection, updateJoin, name, change.joinedMillis(), playerId);
        }
        if (change.playtimeSeconds() != 0) {
            execute(connection, addPlaytime, change.playtimeSeconds(), playerId);
        }
        saveFlag(connection, updatePermissionTrusted, change.permissionTrusted(), playerId);
        saveFlag(connection, updateManuallyTrusted, change.manuallyTrusted(), playerId);
        saveFlag(connection, updateManuallyDenied, change.manuallyDenied(), playerId);
    }

    private static void saveFlag(@NotNull Connection connection, @NotNull String update, @Nullable Boolean flag,
            @NotNull String playerId) throws SQLException {
        if (flag != null) {
            execute(connection, update, flag ? 1 : 0, playerId);
        }
    }

    private static void execute(@NotNull Connection connection, @NotNull String sql, @NotNull Object... parameters)
            throws SQLException {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            for (int index = 0; index < parameters.length; index++) {
                statement.setObject(index + 1, parameters[index]);
            }
            statement.executeUpdate();
        }
    }

    private static @NotNull PlayerRecord read(@NotNull ResultSet results) throws SQLException {
        return new PlayerRecord(UUID.fromString(results.getString("player_id")), results.getString("name"),
                results.getLong("first_seen"), results.getLong("last_seen"), results.getLong("playtime"),
                results.getInt("permission_trusted") != 0, results.getInt("manually_trusted") != 0,
                results.getInt("manually_denied") != 0);
    }

    private static @NotNull String update(@NotNull SqlDialect dialect, @NotNull String assignments) {
        return "UPDATE " + TABLE + " SET " + assignments + ", " + ChangeTracker.COLUMN + " = " + dialect.nowMillis()
                + " WHERE player_id = ?";
    }
}
