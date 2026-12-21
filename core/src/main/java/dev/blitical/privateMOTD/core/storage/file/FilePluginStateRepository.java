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

package dev.blitical.privateMOTD.core.storage.file;

import dev.blitical.privateMOTD.core.storage.PluginStateRepository;
import dev.blitical.privateMOTD.core.storage.StorageException;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;

final class FilePluginStateRepository implements PluginStateRepository {

    private final @NotNull FileTable<String[]> table;

    FilePluginStateRepository(@NotNull FileTable<String[]> table) {
        this.table = Objects.requireNonNull(table, "table");
    }

    @Override
    public void initialize() {
    }

    @Override
    public @Nullable String get(@NotNull String name) throws StorageException {
        String[] entry = table.get(name);
        return entry == null ? null : entry[1];
    }

    @Override
    public void set(@NotNull String name, @NotNull String value) throws StorageException {
        table.put(new String[] {name, value});
    }

    static final class Codec implements RowCodec<String[]> {

        @Override
        public @NotNull String key(@NotNull String[] entry) {
            return entry[0];
        }

        @Override
        public @NotNull String[] encode(@NotNull String[] entry) {
            return entry;
        }

        @Override
        public @NotNull String[] decode(@NotNull String[] fields) {
            if (fields.length != 2) {
                throw new IllegalArgumentException("expected a name and a value");
            }
            return fields;
        }
    }
}
