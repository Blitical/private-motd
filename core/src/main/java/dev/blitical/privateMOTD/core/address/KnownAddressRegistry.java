package dev.blitical.privateMOTD.core.address;

import dev.blitical.privateMOTD.core.storage.StorageException;
import org.jetbrains.annotations.NotNull;

import java.net.InetAddress;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.Executor;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * In-memory view of the known addresses, so pings never touch the database.
 */
public final class KnownAddressRegistry {

    private final @NotNull KnownAddressRepository repository;
    private final @NotNull Executor writeExecutor;
    private final @NotNull Logger logger;
    private final @NotNull ConcurrentMap<String, Set<UUID>> playersByAddress = new ConcurrentHashMap<>();

    public KnownAddressRegistry(@NotNull KnownAddressRepository repository, @NotNull Executor writeExecutor,
                                @NotNull Logger logger) {
        this.repository = Objects.requireNonNull(repository, "repository");
        this.writeExecutor = Objects.requireNonNull(writeExecutor, "writeExecutor");
        this.logger = Objects.requireNonNull(logger, "logger");
    }

    public void load() throws StorageException {
        repository.initialize();
        for (KnownAddress knownAddress : repository.loadAll()) {
            addPlayer(knownAddress.address(), knownAddress.playerId());
        }
    }

    public boolean isKnown(@NotNull InetAddress address) {
        return playersByAddress.containsKey(address.getHostAddress());
    }

    public void remember(@NotNull InetAddress address, @NotNull UUID playerId) {
        KnownAddress knownAddress = new KnownAddress(address.getHostAddress(), playerId, System.currentTimeMillis());
        addPlayer(knownAddress.address(), playerId);

        writeExecutor.execute(() -> {
            try {
                repository.save(knownAddress);
            } catch (StorageException exception) {
                logger.log(Level.WARNING, "Could not save " + knownAddress, exception);
            }
        });
    }

    public void forget(@NotNull UUID playerId) {
        for (String address : playersByAddress.keySet()) {
            playersByAddress.computeIfPresent(address, (ignored, players) -> {
                players.remove(playerId);
                return players.isEmpty() ? null : players;
            });
        }

        writeExecutor.execute(() -> {
            try {
                repository.deleteByPlayer(playerId);
            } catch (StorageException exception) {
                logger.log(Level.WARNING, "Could not delete the known addresses of " + playerId, exception);
            }
        });
    }

    private void addPlayer(@NotNull String address, @NotNull UUID playerId) {
        playersByAddress.compute(address, (ignored, players) -> {
            Set<UUID> addressPlayers = players == null ? ConcurrentHashMap.newKeySet() : players;
            addressPlayers.add(playerId);
            return addressPlayers;
        });
    }
}
