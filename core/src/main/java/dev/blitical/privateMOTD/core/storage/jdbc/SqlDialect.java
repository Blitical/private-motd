package dev.blitical.privateMOTD.core.storage.jdbc;

import org.jetbrains.annotations.NotNull;

/**
 * Only the upsert differs between databases. Both forms run on the old drivers bundled with 1.8.8 servers.
 */
public enum SqlDialect {
    SQLITE("INSERT OR REPLACE INTO %s (address, player_id, last_seen) VALUES (?, ?, ?)"),
    MYSQL("INSERT INTO %s (address, player_id, last_seen) VALUES (?, ?, ?) "
            + "ON DUPLICATE KEY UPDATE last_seen = VALUES(last_seen)");

    private final @NotNull String upsertTemplate;

    SqlDialect(@NotNull String upsertTemplate) {
        this.upsertTemplate = upsertTemplate;
    }

    @NotNull String upsert(@NotNull String table) {
        return String.format(upsertTemplate, table);
    }
}
