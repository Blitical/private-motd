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

public enum StorageType {
    SQLITE(false),
    MYSQL(true),
    MARIADB(true);

    private final boolean remote;

    StorageType(boolean remote) {
        this.remote = remote;
    }

    /**
     * @return whether the data lives on a database server, which needs the {@code mysql} settings
     */
    public boolean remote() {
        return remote;
    }
}
