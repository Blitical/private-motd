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

/**
 * The {@code storage} section of config.yml. The MySQL settings are only read, and only required, for MySQL.
 */
public final class StorageSettings {

    private final @NotNull StorageType type;
    private final @Nullable MySqlSettings mysql;

    public StorageSettings(@NotNull StorageType type, @Nullable MySqlSettings mysql) {
        this.type = Objects.requireNonNull(type, "type");
        if (type == StorageType.MYSQL && mysql == null) {
            throw new IllegalArgumentException("MySQL storage needs MySQL settings");
        }
        this.mysql = mysql;
    }

    public static @NotNull StorageSettings read(@NotNull ConfigNode node) throws ConfigException {
        node.warnUnknownKeys("type", "mysql");

        StorageType type = node.enumValue("type", StorageType.class, StorageType.SQLITE);
        MySqlSettings mysql = type == StorageType.MYSQL ? MySqlSettings.read(node.section("mysql")) : null;
        return new StorageSettings(type, mysql);
    }

    public @NotNull StorageType type() {
        return type;
    }

    /**
     * @return the MySQL settings, never null when {@link #type()} is {@link StorageType#MYSQL}
     */
    public @Nullable MySqlSettings mysql() {
        return mysql;
    }
}
