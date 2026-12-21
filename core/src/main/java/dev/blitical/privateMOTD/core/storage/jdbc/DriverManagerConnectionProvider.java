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

import dev.blitical.privateMOTD.core.config.settings.MySqlSettings;
import org.jetbrains.annotations.NotNull;

import java.io.File;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import java.util.Properties;

/**
 * Opens connections through drivers the server already bundles.
 */
public final class DriverManagerConnectionProvider implements ConnectionProvider {

    private static final List<String> SQLITE_DRIVERS = Arrays.asList("org.sqlite.JDBC");
    // Connector/J 8+ renamed its driver; 1.8.8-era servers still bundle the 5.x name.
    private static final List<String> MYSQL_DRIVERS =
            Arrays.asList("com.mysql.cj.jdbc.Driver", "com.mysql.jdbc.Driver");

    private final @NotNull String url;
    private final @NotNull Properties properties;

    private DriverManagerConnectionProvider(@NotNull List<String> driverClassNames, @NotNull String url,
            @NotNull Properties properties) {
        Objects.requireNonNull(driverClassNames, "driverClassNames");
        this.url = Objects.requireNonNull(url, "url");
        this.properties = Objects.requireNonNull(properties, "properties");

        loadFirstAvailableDriver(driverClassNames);
    }

    public static @NotNull DriverManagerConnectionProvider sqlite(@NotNull File databaseFile) {
        Objects.requireNonNull(databaseFile, "databaseFile");
        return new DriverManagerConnectionProvider(SQLITE_DRIVERS, "jdbc:sqlite:" + databaseFile.getAbsolutePath(),
                new Properties());
    }

    /**
     * @throws IllegalStateException when the server bundles no MySQL driver, as on proxies
     */
    public static @NotNull DriverManagerConnectionProvider mysql(@NotNull MySqlSettings settings) {
        Objects.requireNonNull(settings, "settings");
        Properties properties = settings.connectionProperties();
        properties.setProperty("rewriteBatchedStatements", "true");
        return new DriverManagerConnectionProvider(MYSQL_DRIVERS, "jdbc:mysql://" + settings.address(), properties);
    }

    @Override
    public @NotNull Connection open() throws SQLException {
        return DriverManager.getConnection(url, properties);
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
