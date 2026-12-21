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

package dev.blitical.privateMOTD.core.address;

import dev.blitical.privateMOTD.core.storage.RecordSync;
import dev.blitical.privateMOTD.core.storage.StorageException;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.net.InetAddress;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.Executor;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * In-memory view of which players joined from which addresses and when, so pings never touch the database. Writes
 * apply immediately and are saved on {@code writeExecutor}, which must be single-threaded.
 */
public final class KnownAddressRegistry implements RecordSync.Records {

    private final @NotNull KnownAddressRepository repository;
    private final @NotNull Executor writeExecutor;
    private final @NotNull Logger logger;
    private final @NotNull RecordSync sync;
    private final @NotNull ConcurrentMap<String, ConcurrentMap<UUID, Long>> lastSeenByAddress =
            new ConcurrentHashMap<>();
    private final @NotNull ConcurrentMap<UUID, String> latestAddressByPlayer = new ConcurrentHashMap<>();
    private final @NotNull ConcurrentMap<String, KnownAddress> pending = new ConcurrentHashMap<>();

    public KnownAddressRegistry(@NotNull KnownAddressRepository repository, @NotNull Executor writeExecutor,
            @NotNull Logger logger) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.writeExecutor = Objects.requireNonNull(writeExecutor, "writeExecutor");
        this.logger = Objects.requireNonNull(logger, "logger");
        this.sync = new RecordSync("known addresses", this, writeExecutor, logger);
    }

    public @NotNull RecordSync sync() {
        return sync;
    }

    @Override
    public void load() throws StorageException {
        for (KnownAddress knownAddress : repository.loadAll()) {
            put(knownAddress.address(), knownAddress.playerId(), knownAddress.lastSeenMillis());
        }
    }

    @Override
    public void refresh() throws StorageException {
        for (KnownAddress knownAddress : repository.loadChanged()) {
            put(knownAddress.address(), knownAddress.playerId(), knownAddress.lastSeenMillis());
        }
    }

    @Override
    public void save() throws StorageException {
        List<KnownAddress> unsaved = new ArrayList<>(pending.size());
        for (String key : pending.keySet()) {
            KnownAddress knownAddress = pending.remove(key);
            if (knownAddress != null) {
                unsaved.add(knownAddress);
            }
        }
        if (unsaved.isEmpty()) {
            return;
        }

        try {
            repository.save(unsaved);
        } catch (StorageException | RuntimeException exception) {
            unsaved.forEach(this::queue);
            throw exception;
        }
    }

    /**
     * @return the players seen at the address and when each last joined from it; a live read-only view
     */
    public @NotNull Map<UUID, Long> playersAt(@NotNull String address) {
        Map<UUID, Long> players = lastSeenByAddress.get(address);
        return players == null ? Collections.<UUID, Long>emptyMap() : Collections.unmodifiableMap(players);
    }

    public @Nullable String latestAddress(@NotNull UUID playerId) {
        return latestAddressByPlayer.get(playerId);
    }

    /**
     * @return every address the player joined from and when they last did; scans every address, so keep it to
     *         commands
     */
    public @NotNull Map<String, Long> addressesOf(@NotNull UUID playerId) {
        Map<String, Long> addresses = new HashMap<>();
        for (Map.Entry<String, ConcurrentMap<UUID, Long>> entry : lastSeenByAddress.entrySet()) {
            Long lastSeen = entry.getValue().get(playerId);
            if (lastSeen != null) {
                addresses.put(entry.getKey(), lastSeen);
            }
        }
        return addresses;
    }

    public int size() {
        return lastSeenByAddress.size();
    }

    public void remember(@NotNull InetAddress address, @NotNull UUID playerId, long nowMillis) {
        KnownAddress knownAddress = new KnownAddress(KnownAddress.text(address), playerId, nowMillis);
        put(knownAddress.address(), playerId, nowMillis);
        queue(knownAddress);
        sync.requestSave();
    }

    public void forget(@NotNull UUID playerId) {
        for (String address : lastSeenByAddress.keySet()) {
            removePlayer(address, playerId);
        }
        latestAddressByPlayer.remove(playerId);
        pending.values().removeIf(unsaved -> unsaved.playerId().equals(playerId));

        writeExecutor.execute(() -> {
            try {
                repository.deleteByPlayer(playerId);
            } catch (StorageException exception) {
                logger.log(Level.WARNING, "Could not delete the known addresses of " + playerId, exception);
            }
        });
    }

    /**
     * Forgets every address last used before {@code cutoffMillis}.
     */
    public void forgetOlderThan(long cutoffMillis) {
        Set<UUID> lostLatestAddress = new HashSet<>();
        for (String address : lastSeenByAddress.keySet()) {
            for (UUID playerId : removeOlderThan(address, cutoffMillis)) {
                if (latestAddressByPlayer.remove(playerId, address)) {
                    lostLatestAddress.add(playerId);
                }
            }
        }

        // A player whose latest address expired falls back to their newest remaining one, which may be the same
        // address when they joined from it again just now.
        for (UUID playerId : lostLatestAddress) {
            for (Map.Entry<String, Long> address : addressesOf(playerId).entrySet()) {
                put(address.getKey(), playerId, address.getValue());
            }
        }

        writeExecutor.execute(() -> {
            try {
                repository.deleteOlderThan(cutoffMillis);
            } catch (StorageException exception) {
                logger.log(Level.WARNING, "Could not delete expired known addresses", exception);
            }
        });
    }

    private void queue(@NotNull KnownAddress knownAddress) {
        pending.merge(knownAddress.address() + ' ' + knownAddress.playerId(), knownAddress,
                (first, second) -> second.lastSeenMillis() >= first.lastSeenMillis() ? second : first);
    }

    private void put(@NotNull String address, @NotNull UUID playerId, long lastSeenMillis) {
        // Added inside the lock of the address, as removing its last player drops the whole map.
        lastSeenByAddress.compute(address, (ignored, current) -> {
            ConcurrentMap<UUID, Long> players = current == null ? new ConcurrentHashMap<>() : current;
            players.merge(playerId, lastSeenMillis, Math::max);
            return players;
        });
        latestAddressByPlayer.merge(playerId, address, (current, candidate) -> {
            Long currentSeen = playersAt(current).get(playerId);
            return currentSeen == null || lastSeenMillis >= currentSeen ? candidate : current;
        });
    }

    private @NotNull List<UUID> removeOlderThan(@NotNull String address, long cutoffMillis) {
        List<UUID> removed = new ArrayList<>();
        lastSeenByAddress.computeIfPresent(address, (ignored, players) -> {
            for (Map.Entry<UUID, Long> sighting : players.entrySet()) {
                if (sighting.getValue() < cutoffMillis) {
                    players.remove(sighting.getKey());
                    removed.add(sighting.getKey());
                }
            }
            return players.isEmpty() ? null : players;
        });
        return removed;
    }

    private void removePlayer(@NotNull String address, @NotNull UUID playerId) {
        lastSeenByAddress.computeIfPresent(address, (ignored, players) -> {
            players.remove(playerId);
            return players.isEmpty() ? null : players;
        });
    }
}
