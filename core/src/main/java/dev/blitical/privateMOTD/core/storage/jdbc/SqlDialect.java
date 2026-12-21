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
import java.util.Objects;

/**
 * What differs between databases. Every form runs on the old drivers bundled with 1.8.8 servers.
 */
public enum SqlDialect {
    SQLITE("INSERT OR IGNORE INTO ", "CAST(strftime('%s', 'now') AS INTEGER) * 1000") {
        @Override
        @NotNull String upsert(@NotNull String table, @NotNull List<String> keyColumns,
                @NotNull List<String> valueColumns) {
            return "INSERT OR REPLACE INTO " + table + insertColumns(keyColumns, valueColumns);
        }
    },
    // UTC, as local time repeats an hour when daylight saving ends.
    MYSQL("INSERT IGNORE INTO ", "TIMESTAMPDIFF(SECOND, '1970-01-01', UTC_TIMESTAMP()) * 1000") {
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

    private final @NotNull String insertIfMissing;
    private final @NotNull String nowMillis;

    SqlDialect(@NotNull String insertIfMissing, @NotNull String nowMillis) {
        this.insertIfMissing = Objects.requireNonNull(insertIfMissing, "insertIfMissing");
        this.nowMillis = Objects.requireNonNull(nowMillis, "nowMillis");
    }

    /**
     * Builds a statement that inserts a row, or replaces the values of the row with the same key. Parameters are
     * the key columns followed by the value columns.
     */
    abstract @NotNull String upsert(@NotNull String table, @NotNull List<String> keyColumns,
            @NotNull List<String> valueColumns);

    /**
     * @return the start of an insert that leaves an existing row with the same key alone
     */
    @NotNull String insertIfMissing() {
        return insertIfMissing;
    }

    /**
     * @return an expression for the database's own clock in milliseconds, which servers sharing it agree on
     */
    @NotNull String nowMillis() {
        return nowMillis;
    }

    private static @NotNull String insertColumns(@NotNull List<String> keyColumns,
            @NotNull List<String> valueColumns) {
        List<String> columns = new ArrayList<>(keyColumns);
        columns.addAll(valueColumns);
        String placeholders = String.join(", ", Collections.nCopies(columns.size(), "?"));
        return " (" + String.join(", ", columns) + ") VALUES (" + placeholders + ')';
    }
}
