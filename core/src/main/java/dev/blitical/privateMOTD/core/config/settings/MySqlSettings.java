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

package dev.blitical.privateMOTD.core.config.settings;

import dev.blitical.privateMOTD.core.config.ConfigException;
import dev.blitical.privateMOTD.core.config.ConfigNode;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;
import java.util.Properties;

/**
 * Deliberately has no {@code toString()}, so the password never ends up in a log.
 */
public final class MySqlSettings {

    private static final int CONNECT_TIMEOUT_MILLIS = 5000;
    private static final int READ_TIMEOUT_MILLIS = 10_000;

    private final @NotNull String host;
    private final int port;
    private final @NotNull String database;
    private final @NotNull String username;
    private final @NotNull String password;

    public MySqlSettings(@NotNull String host, int port, @NotNull String database, @NotNull String username,
            @NotNull String password) {
        this.host = Objects.requireNonNull(host, "host");
        this.port = port;
        this.database = Objects.requireNonNull(database, "database");
        this.username = Objects.requireNonNull(username, "username");
        this.password = Objects.requireNonNull(password, "password");
    }

    public static @NotNull MySqlSettings read(@NotNull ConfigNode node) throws ConfigException {
        node.warnUnknownKeys("host", "port", "database", "username", "password");
        return new MySqlSettings(node.string("host", "localhost"), node.integer("port", 3306, 1, 65535),
                node.string("database"), node.string("username"), node.string("password", ""));
    }

    /**
     * @return the part of a JDBC URL after the slashes
     */
    public @NotNull String address() {
        return host + ':' + port + '/' + database;
    }

    /**
     * @return new driver properties, with names both the MySQL and the MariaDB driver understand
     */
    public @NotNull Properties connectionProperties() {
        Properties properties = new Properties();
        properties.setProperty("user", username);
        properties.setProperty("password", password);
        // Without these an unreachable database blocks startup and shutdown for as long as the system allows.
        properties.setProperty("connectTimeout", String.valueOf(CONNECT_TIMEOUT_MILLIS));
        properties.setProperty("socketTimeout", String.valueOf(READ_TIMEOUT_MILLIS));
        return properties;
    }
}
