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

import org.jetbrains.annotations.NotNull;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.logging.Logger;

/**
 * Finds the rows of one table that changed since the last look, through a column every write sets to the database's
 * clock. Not thread-safe.
 */
final class ChangeTracker {

    static final String COLUMN = "updated_at";
    // Rows become visible when their transaction ends, which is later than the time they carry.
    private static final long OVERLAP_MILLIS = 15_000;

    private final @NotNull String table;
    private final @NotNull String columns;
    private final @NotNull SqlDialect dialect;
    private final @NotNull Logger logger;
    private long seenUntilMillis;
    private boolean warnedAboutRows;

    /**
     * @param columns the columns to read, separated by commas
     */
    ChangeTracker(@NotNull String table, @NotNull String columns, @NotNull SqlDialect dialect,
            @NotNull Logger logger) {
        this.table = Objects.requireNonNull(table, "table");
        this.columns = Objects.requireNonNull(columns, "columns");
        this.dialect = Objects.requireNonNull(dialect, "dialect");
        this.logger = Objects.requireNonNull(logger, "logger");
    }

    /**
     * Adds the column to tables from before it existed, and to new ones.
     */
    void initialize(@NotNull Connection connection) throws SQLException {
        if (hasColumn(connection)) {
            return;
        }
        try (Statement statement = connection.createStatement()) {
            statement.executeUpdate("ALTER TABLE " + table + " ADD COLUMN " + COLUMN + " BIGINT NOT NULL DEFAULT 0");
            statement.executeUpdate("CREATE INDEX " + table + "_updated ON " + table + " (" + COLUMN + ')');
        } catch (SQLException exception) {
            // Another server sharing the database may have added it at the same moment.
            if (!hasColumn(connection)) {
                throw exception;
            }
        }
    }

    <T> @NotNull List<T> loadAll(@NotNull Connection connection, @NotNull RowReader<T> reader) throws SQLException {
        return load(connection, reader, Long.MIN_VALUE);
    }

    <T> @NotNull List<T> loadChanged(@NotNull Connection connection, @NotNull RowReader<T> reader)
            throws SQLException {
        return load(connection, reader, seenUntilMillis - OVERLAP_MILLIS);
    }

    private <T> @NotNull List<T> load(@NotNull Connection connection, @NotNull RowReader<T> reader, long sinceMillis)
            throws SQLException {
        long nowMillis = databaseMillis(connection);
        String query = "SELECT " + columns + " FROM " + table + " WHERE " + COLUMN + " >= ?";
        try (PreparedStatement statement = connection.prepareStatement(query)) {
            statement.setLong(1, sinceMillis);
            try (ResultSet results = statement.executeQuery()) {
                List<T> rows = new ArrayList<>();
                while (results.next()) {
                    try {
                        rows.add(reader.read(results));
                    } catch (IllegalArgumentException exception) {
                        warnAboutRow(exception);
                    }
                }
                seenUntilMillis = nowMillis;
                return rows;
            }
        }
    }

    private void warnAboutRow(@NotNull IllegalArgumentException problem) {
        if (!warnedAboutRows) {
            warnedAboutRows = true;
            logger.warning("Skipping unreadable rows of " + table + ", such as: " + problem.getMessage());
        }
    }

    private long databaseMillis(@NotNull Connection connection) throws SQLException {
        try (Statement statement = connection.createStatement();
                ResultSet results = statement.executeQuery("SELECT " + dialect.nowMillis())) {
            results.next();
            return results.getLong(1);
        }
    }

    private boolean hasColumn(@NotNull Connection connection) throws SQLException {
        DatabaseMetaData metaData = connection.getMetaData();
        try (ResultSet results = metaData.getColumns(connection.getCatalog(), null, table, COLUMN)) {
            return results.next();
        }
    }

    @FunctionalInterface
    interface RowReader<T> {

        @NotNull T read(@NotNull ResultSet results) throws SQLException;
    }
}
