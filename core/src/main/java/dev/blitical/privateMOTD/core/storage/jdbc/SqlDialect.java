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

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Only the upsert differs between databases. Both forms run on the old drivers bundled with 1.8.8 servers.
 */
public enum SqlDialect {
    SQLITE {
        @Override
        @NotNull String upsert(@NotNull String table, @NotNull List<String> keyColumns,
                @NotNull List<String> valueColumns) {
            return "INSERT OR REPLACE INTO " + table + insertColumns(keyColumns, valueColumns);
        }
    },
    MYSQL {
        @Override
        @NotNull String upsert(@NotNull String table, @NotNull List<String> keyColumns,
                @NotNull List<String> valueColumns) {
            List<String> updates = new ArrayList<>(valueColumns.size());
            for (String column : valueColumns) {
                updates.add(column + " = VALUES(" + column + ')');
            }
            return "INSERT INTO " + table + insertColumns(keyColumns, valueColumns)
                    + " ON DUPLICATE KEY UPDATE " + String.join(", ", updates);
        }
    };

    /**
     * Builds a statement that inserts a row, or replaces the values of the row with the same key. Parameters are
     * the key columns followed by the value columns.
     */
    abstract @NotNull String upsert(@NotNull String table, @NotNull List<String> keyColumns,
            @NotNull List<String> valueColumns);

    private static @NotNull String insertColumns(@NotNull List<String> keyColumns,
            @NotNull List<String> valueColumns) {
        List<String> columns = new ArrayList<>(keyColumns);
        columns.addAll(valueColumns);
        String placeholders = String.join(", ", Collections.nCopies(columns.size(), "?"));
        return " (" + String.join(", ", columns) + ") VALUES (" + placeholders + ')';
    }
}
