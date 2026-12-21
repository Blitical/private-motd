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

package dev.blitical.privateMOTD.core.player;

import dev.blitical.privateMOTD.core.storage.StorageException;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.Executor;
import java.util.function.UnaryOperator;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Every known player, in memory so pings and logins never wait on the database. Changes apply immediately and are
 * saved in order on {@code writeExecutor}, which must be single-threaded.
 */
public final class PlayerDirectory {

    private final @NotNull PlayerRepository repository;
    private final @NotNull Executor writeExecutor;
    private final @NotNull Logger logger;
    private final @NotNull ConcurrentMap<UUID, PlayerRecord> players = new ConcurrentHashMap<>();
    private final @NotNull ConcurrentMap<String, UUID> idsByName = new ConcurrentHashMap<>();

    public PlayerDirectory(@NotNull PlayerRepository repository, @NotNull Executor writeExecutor,
            @NotNull Logger logger) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.writeExecutor = Objects.requireNonNull(writeExecutor, "writeExecutor");
        this.logger = Objects.requireNonNull(logger, "logger");
    }

    public void load() throws StorageException {
        for (PlayerRecord record : repository.loadAll()) {
            players.put(record.id(), record);
            idsByName.put(nameKey(record.name()), record.id());
        }
    }

    public @Nullable PlayerRecord get(@NotNull UUID id) {
        return players.get(id);
    }

    public @Nullable PlayerRecord findByName(@NotNull String name) {
        UUID id = idsByName.get(nameKey(name));
        return id == null ? null : players.get(id);
    }

    /**
     * @return the player with that name, or with that UUID when the input is one
     */
    public @Nullable PlayerRecord find(@NotNull String nameOrId) {
        PlayerRecord byName = findByName(nameOrId);
        if (byName != null || nameOrId.length() != 36) {
            return byName;
        }
        try {
            return players.get(UUID.fromString(nameOrId));
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }

    public @NotNull List<String> names() {
        List<String> names = new ArrayList<>(players.size());
        for (PlayerRecord record : players.values()) {
            names.add(record.name());
        }
        return names;
    }

    public int size() {
        return players.size();
    }

    public void recordJoin(@NotNull UUID id, @NotNull String name, long nowMillis, boolean hasPermission) {
        PlayerRecord previous = players.get(id);
        if (previous != null && !previous.name().equalsIgnoreCase(name)) {
            idsByName.remove(nameKey(previous.name()), id);
        }
        idsByName.put(nameKey(name), id);

        update(id, record -> record == null
                ? PlayerRecord.firstJoin(id, name, nowMillis).withJoin(name, nowMillis, hasPermission)
                : record.withJoin(name, nowMillis, hasPermission));
    }

    public void addPlaytime(@NotNull UUID id, long seconds) {
        if (seconds > 0) {
            updateExisting(id, record -> record.withPlaytimeAdded(seconds));
        }
    }

    public void setPermissionTrusted(@NotNull UUID id, boolean trusted) {
        PlayerRecord record = players.get(id);
        if (record != null && record.permissionTrusted() != trusted) {
            updateExisting(id, existing -> existing.withPermissionTrusted(trusted));
        }
    }

    /**
     * @return whether the player is known; unknown players cannot be trusted manually
     */
    public boolean setManuallyTrusted(@NotNull UUID id, boolean trusted) {
        return updateExisting(id, record -> record.withManuallyTrusted(trusted));
    }

    /**
     * @return whether the player is known; unknown players cannot be denied manually
     */
    public boolean setManuallyDenied(@NotNull UUID id, boolean denied) {
        return updateExisting(id, record -> record.withManuallyDenied(denied));
    }

    private boolean updateExisting(@NotNull UUID id, @NotNull UnaryOperator<PlayerRecord> change) {
        if (!players.containsKey(id)) {
            return false;
        }
        update(id, record -> record == null ? null : change.apply(record));
        return true;
    }

    private void update(@NotNull UUID id, @NotNull UnaryOperator<PlayerRecord> change) {
        PlayerRecord updated = players.compute(id, (ignored, record) -> change.apply(record));
        if (updated == null) {
            return;
        }

        // Saving the latest record, not this change's, keeps the database right when saves are queued out of order.
        writeExecutor.execute(() -> {
            PlayerRecord latest = players.get(id);
            if (latest == null) {
                return;
            }
            try {
                repository.save(latest);
            } catch (StorageException exception) {
                logger.log(Level.WARNING, "Could not save the record of " + latest.name(), exception);
            }
        });
    }

    private static @NotNull String nameKey(@NotNull String name) {
        return name.toLowerCase(Locale.ROOT);
    }
}
