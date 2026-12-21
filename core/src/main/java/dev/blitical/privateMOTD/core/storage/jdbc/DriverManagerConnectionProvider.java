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

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/**
 * Opens connections through drivers the server already bundles, so the plugin ships none of its own.
 */
public final class DriverManagerConnectionProvider implements ConnectionProvider {

    private static final List<String> SQLITE_DRIVERS = Arrays.asList("org.sqlite.JDBC");
    // Connector/J 8+ renamed its driver; 1.8.8-era servers still bundle the 5.x name.
    private static final List<String> MYSQL_DRIVERS =
            Arrays.asList("com.mysql.cj.jdbc.Driver", "com.mysql.jdbc.Driver");

    private final @NotNull String url;
    private final @Nullable String username;
    private final @Nullable String password;

    public DriverManagerConnectionProvider(@NotNull List<String> driverClassNames, @NotNull String url,
            @Nullable String username, @Nullable String password) {
        Objects.requireNonNull(driverClassNames, "driverClassNames");
        this.url = Objects.requireNonNull(url, "url");
        this.username = username;
        this.password = password;

        loadFirstAvailableDriver(driverClassNames);
    }

    public static @NotNull DriverManagerConnectionProvider sqlite(@NotNull File databaseFile) {
        Objects.requireNonNull(databaseFile, "databaseFile");
        return new DriverManagerConnectionProvider(SQLITE_DRIVERS, "jdbc:sqlite:" + databaseFile.getAbsolutePath(),
                null, null);
    }

    public static @NotNull DriverManagerConnectionProvider mysql(@NotNull String host, int port,
            @NotNull String database, @NotNull String username, @NotNull String password) {
        Objects.requireNonNull(host, "host");
        Objects.requireNonNull(database, "database");
        String url = "jdbc:mysql://" + host + ':' + port + '/' + database;
        return new DriverManagerConnectionProvider(MYSQL_DRIVERS, url, username, password);
    }

    @Override
    public @NotNull Connection open() throws SQLException {
        return username == null
                ? DriverManager.getConnection(url)
                : DriverManager.getConnection(url, username, password);
    }

    private static void loadFirstAvailableDriver(@NotNull List<String> driverClassNames) {
        for (String driverClassName : driverClassNames) {
            try {
                Class.forName(driverClassName);
                return;
            } catch (ClassNotFoundException ignored) {
                // Try the next candidate.
            }
        }
        throw new IllegalStateException("None of these JDBC drivers are available: " + driverClassNames);
    }
}
