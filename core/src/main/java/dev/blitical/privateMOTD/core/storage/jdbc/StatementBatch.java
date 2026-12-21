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
import org.jetbrains.annotations.Nullable;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.Objects;

/**
 * One statement sent with many sets of parameters at once. Nothing is prepared or sent when none are added.
 */
final class StatementBatch implements AutoCloseable {

    private final @NotNull Connection connection;
    private final @NotNull String sql;
    private @Nullable PreparedStatement statement;

    StatementBatch(@NotNull Connection connection, @NotNull String sql) {
        this.connection = Objects.requireNonNull(connection, "connection");
        this.sql = Objects.requireNonNull(sql, "sql");
    }

    void add(@NotNull Object... parameters) throws SQLException {
        PreparedStatement prepared = statement;
        if (prepared == null) {
            prepared = connection.prepareStatement(sql);
            statement = prepared;
        }
        for (int index = 0; index < parameters.length; index++) {
            prepared.setObject(index + 1, parameters[index]);
        }
        prepared.addBatch();
    }

    void execute() throws SQLException {
        PreparedStatement prepared = statement;
        if (prepared != null) {
            prepared.executeBatch();
        }
    }

    @Override
    public void close() throws SQLException {
        PreparedStatement prepared = statement;
        if (prepared != null) {
            prepared.close();
        }
    }
}
