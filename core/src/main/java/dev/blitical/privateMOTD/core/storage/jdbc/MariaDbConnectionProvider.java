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
import org.mariadb.jdbc.Driver;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Objects;
import java.util.Properties;

/**
 * Opens connections through the MariaDB driver inside the plugin jar, which also understands MySQL servers.
 */
final class MariaDbConnectionProvider implements ConnectionProvider {

    private final @NotNull Driver driver = new Driver();
    private final @NotNull String url;
    private final @NotNull Properties properties;

    MariaDbConnectionProvider(@NotNull MySqlSettings settings) {
        Objects.requireNonNull(settings, "settings");
        this.url = "jdbc:mariadb://" + settings.address();
        this.properties = settings.connectionProperties();
        // MySQL 8 only accepts a password over a connection without TLS after handing out its public key.
        properties.setProperty("allowPublicKeyRetrieval", "true");
    }

    @Override
    public @NotNull Connection open() throws SQLException {
        // Asked directly: DriverManager does not find drivers inside plugins.
        return Objects.requireNonNull(driver.connect(url, properties), "connection");
    }
}
