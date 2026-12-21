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

import dev.blitical.privateMOTD.core.player.PlayerChange;
import dev.blitical.privateMOTD.core.player.PlayerRecord;
import dev.blitical.privateMOTD.core.player.PlayerRepository;
import dev.blitical.privateMOTD.core.storage.StorageException;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Objects;
import java.util.UUID;

final class FilePlayerRepository implements PlayerRepository {

    private final @NotNull FileTable<PlayerRecord> table;

    FilePlayerRepository(@NotNull FileTable<PlayerRecord> table) {
        this.table = Objects.requireNonNull(table, "table");
    }

    @Override
    public void initialize() {
    }

    @Override
    public @NotNull Collection<PlayerRecord> loadAll() throws StorageException {
        return new ArrayList<>(table.values());
    }

    @Override
    public @NotNull Collection<PlayerRecord> loadChanged() {
        return Collections.emptyList();
    }

    @Override
    public void save(@NotNull Collection<PlayerChange> changes) throws StorageException {
        for (PlayerChange change : changes) {
            PlayerRecord changed = change.applyTo(table.get(change.playerId().toString()));
            if (changed != null) {
                table.put(changed);
            }
        }
    }

    static final class Codec implements RowCodec<PlayerRecord> {

        private static final int FIELDS = 8;

        @Override
        public @NotNull String key(@NotNull PlayerRecord record) {
            return record.id().toString();
        }

        @Override
        public @NotNull String[] encode(@NotNull PlayerRecord record) {
            return new String[] {record.id().toString(), record.name(), Long.toString(record.firstSeenMillis()),
                    Long.toString(record.lastSeenMillis()), Long.toString(record.playtimeSeconds()),
                    flag(record.permissionTrusted()), flag(record.manuallyTrusted()), flag(record.manuallyDenied())};
        }

        @Override
        public @NotNull PlayerRecord decode(@NotNull String[] fields) {
            if (fields.length != FIELDS) {
                throw new IllegalArgumentException("expected " + FIELDS + " fields, found " + fields.length);
            }
            return new PlayerRecord(UUID.fromString(fields[0]), fields[1], Long.parseLong(fields[2]),
                    Long.parseLong(fields[3]), Long.parseLong(fields[4]), "1".equals(fields[5]),
                    "1".equals(fields[6]), "1".equals(fields[7]));
        }

        private static @NotNull String flag(boolean set) {
            return set ? "1" : "0";
        }
    }
}
