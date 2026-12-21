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

/**
 * Deliberately has no {@code toString()}, so the password never ends up in a log.
 */
public final class MySqlSettings {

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

    public @NotNull String host() {
        return host;
    }

    public int port() {
        return port;
    }

    public @NotNull String database() {
        return database;
    }

    public @NotNull String username() {
        return username;
    }

    public @NotNull String password() {
        return password;
    }
}
