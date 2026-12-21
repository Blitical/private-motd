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

import dev.blitical.privateMOTD.core.address.KnownAddress;
import dev.blitical.privateMOTD.core.address.KnownAddressRepository;
import dev.blitical.privateMOTD.core.storage.StorageException;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Objects;
import java.util.UUID;

final class FileKnownAddressRepository implements KnownAddressRepository {

    private final @NotNull FileTable<KnownAddress> table;

    FileKnownAddressRepository(@NotNull FileTable<KnownAddress> table) {
        this.table = Objects.requireNonNull(table, "table");
    }

    @Override
    public void initialize() {
    }

    @Override
    public @NotNull Collection<KnownAddress> loadAll() throws StorageException {
        return new ArrayList<>(table.values());
    }

    @Override
    public @NotNull Collection<KnownAddress> loadChanged() {
        return Collections.emptyList();
    }

    @Override
    public void save(@NotNull Collection<KnownAddress> knownAddresses) throws StorageException {
        for (KnownAddress knownAddress : knownAddresses) {
            table.put(knownAddress);
        }
    }

    @Override
    public void deleteByPlayer(@NotNull UUID playerId) throws StorageException {
        table.removeIf(knownAddress -> knownAddress.playerId().equals(playerId));
    }

    @Override
    public void deleteOlderThan(long cutoffMillis) throws StorageException {
        table.removeIf(knownAddress -> knownAddress.lastSeenMillis() < cutoffMillis);
    }

    static final class Codec implements RowCodec<KnownAddress> {

        @Override
        public @NotNull String key(@NotNull KnownAddress knownAddress) {
            return knownAddress.address() + ' ' + knownAddress.playerId();
        }

        @Override
        public @NotNull String[] encode(@NotNull KnownAddress knownAddress) {
            return new String[] {knownAddress.address(), knownAddress.playerId().toString(),
                    Long.toString(knownAddress.lastSeenMillis())};
        }

        @Override
        public @NotNull KnownAddress decode(@NotNull String[] fields) {
            if (fields.length != 3) {
                throw new IllegalArgumentException("expected an address, a UUID and a time");
            }
            return new KnownAddress(fields[0], UUID.fromString(fields[1]), Long.parseLong(fields[2]));
        }
    }
}
