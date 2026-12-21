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

import dev.blitical.privateMOTD.core.storage.RecordSync;
import dev.blitical.privateMOTD.core.storage.StorageException;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.Executor;
import java.util.logging.Logger;

/**
 * Every known player, in memory so pings and logins never wait on the database. Changes apply immediately and are
 * saved on {@code writeExecutor}, which must be single-threaded.
 */
public final class PlayerDirectory implements RecordSync.Records {

    private final @NotNull PlayerRepository repository;
    private final @NotNull RecordSync sync;
    private final @NotNull ConcurrentMap<UUID, PlayerRecord> players = new ConcurrentHashMap<>();
    private final @NotNull ConcurrentMap<String, UUID> idsByName = new ConcurrentHashMap<>();
    private final @NotNull ConcurrentMap<UUID, PlayerChange> pending = new ConcurrentHashMap<>();

    public PlayerDirectory(@NotNull PlayerRepository repository, @NotNull Executor writeExecutor,
            @NotNull Logger logger) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.sync = new RecordSync("player records", this, writeExecutor, logger);
    }

    public @NotNull RecordSync sync() {
        return sync;
    }

    @Override
    public void load() throws StorageException {
        for (PlayerRecord record : repository.loadAll()) {
            accept(record);
        }
    }

    @Override
    public void refresh() throws StorageException {
        for (PlayerRecord record : repository.loadChanged()) {
            accept(record);
        }
    }

    @Override
    public void save() throws StorageException {
        List<PlayerChange> changes = new ArrayList<>(pending.size());
        for (UUID id : pending.keySet()) {
            PlayerChange change = pending.remove(id);
            if (change != null) {
                changes.add(change);
            }
        }
        if (changes.isEmpty()) {
            return;
        }

        try {
            repository.save(changes);
        } catch (StorageException | RuntimeException exception) {
            for (PlayerChange change : changes) {
                pending.merge(change.playerId(), change, (later, failed) -> failed.then(later));
            }
            throw exception;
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
        change(PlayerChange.joined(id, name, nowMillis, hasPermission));
    }

    public void addPlaytime(@NotNull UUID id, long seconds) {
        if (seconds > 0) {
            change(PlayerChange.played(id, seconds));
        }
    }

    public void addPlaytime(@NotNull Map<UUID, Long> secondsByPlayer) {
        for (Map.Entry<UUID, Long> played : secondsByPlayer.entrySet()) {
            apply(PlayerChange.played(played.getKey(), played.getValue()));
        }
        sync.requestSave();
    }

    public void setPermissionTrusted(@NotNull UUID id, boolean trusted) {
        PlayerRecord record = players.get(id);
        if (record != null && record.permissionTrusted() != trusted) {
            change(PlayerChange.permissionTrusted(id, trusted));
        }
    }

    /**
     * @return whether the player is known; unknown players cannot be trusted manually
     */
    public boolean setManuallyTrusted(@NotNull UUID id, boolean trusted) {
        return change(PlayerChange.manuallyTrusted(id, trusted));
    }

    /**
     * @return whether the player is known; unknown players cannot be denied manually
     */
    public boolean setManuallyDenied(@NotNull UUID id, boolean denied) {
        return change(PlayerChange.manuallyDenied(id, denied));
    }

    /**
     * @return whether the player is known, which joining makes them; changes to unknown players are dropped
     */
    private boolean change(@NotNull PlayerChange change) {
        boolean known = apply(change);
        if (known) {
            sync.requestSave();
        }
        return known;
    }

    private boolean apply(@NotNull PlayerChange change) {
        UUID id = change.playerId();
        PlayerRecord previous = players.get(id);
        // Queued while the record is locked, so a refresh sees either both the change and its effect, or neither.
        PlayerRecord updated = players.compute(id, (ignored, record) -> {
            PlayerRecord changed = change.applyTo(record);
            if (changed != null) {
                pending.merge(id, change, PlayerChange::then);
            }
            return changed;
        });
        if (updated == null) {
            return false;
        }

        index(previous, updated);
        return true;
    }

    /**
     * Takes over a record from the storage, with the changes on top that are not saved yet.
     */
    private void accept(@NotNull PlayerRecord stored) {
        PlayerRecord previous = players.get(stored.id());
        PlayerRecord updated = players.compute(stored.id(), (id, ignored) -> {
            PlayerChange unsaved = pending.get(id);
            return unsaved == null ? stored : unsaved.applyTo(stored);
        });
        index(previous, updated);
    }

    private void index(@Nullable PlayerRecord previous, @NotNull PlayerRecord updated) {
        String key = nameKey(updated.name());
        if (previous != null && !nameKey(previous.name()).equals(key)) {
            idsByName.remove(nameKey(previous.name()), previous.id());
        }
        // Names can be reused after a rename; the player seen with it last is the one who has it now.
        idsByName.merge(key, updated.id(), (currentId, candidateId) -> {
            PlayerRecord current = players.get(currentId);
            boolean outdated = current == null || !nameKey(current.name()).equals(key)
                    || current.lastSeenMillis() <= updated.lastSeenMillis();
            return outdated ? candidateId : currentId;
        });
    }

    private static @NotNull String nameKey(@NotNull String name) {
        return name.toLowerCase(Locale.ROOT);
    }
}
