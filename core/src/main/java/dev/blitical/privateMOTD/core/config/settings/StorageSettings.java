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
import org.jetbrains.annotations.Nullable;

import java.util.Objects;
import java.util.regex.Pattern;

/**
 * The {@code storage} section of config.yml. The MySQL settings are only read, and only required, for MySQL.
 */
public final class StorageSettings {

    private static final Pattern SERVER_NAME = Pattern.compile("[A-Za-z0-9_-]{0,40}");

    private final @NotNull StorageType type;
    private final @NotNull String serverName;
    private final @Nullable MySqlSettings mysql;

    public StorageSettings(@NotNull StorageType type, @NotNull String serverName, @Nullable MySqlSettings mysql) {
        this.type = Objects.requireNonNull(type, "type");
        this.serverName = Objects.requireNonNull(serverName, "serverName");
        if (type == StorageType.MYSQL && mysql == null) {
            throw new IllegalArgumentException("MySQL storage needs MySQL settings");
        }
        this.mysql = mysql;
    }

    public static @NotNull StorageSettings read(@NotNull ConfigNode node) throws ConfigException {
        node.warnUnknownKeys("type", "server_name", "mysql");

        StorageType type = node.enumValue("type", StorageType.class, StorageType.SQLITE);
        String serverName = node.string("server_name", "");
        if (!SERVER_NAME.matcher(serverName).matches()) {
            throw node.error("server_name", "may only use up to 40 letters, digits, '-' and '_'");
        }
        MySqlSettings mysql = type == StorageType.MYSQL ? MySqlSettings.read(node.section("mysql")) : null;
        return new StorageSettings(type, serverName, mysql);
    }

    public @NotNull StorageType type() {
        return type;
    }

    /**
     * @return the name servers sharing a database are told apart by, empty when the owner chose none
     */
    public @NotNull String serverName() {
        return serverName;
    }

    /**
     * @return the MySQL settings, never null when {@link #type()} is {@link StorageType#MYSQL}
     */
    public @Nullable MySqlSettings mysql() {
        return mysql;
    }
}
