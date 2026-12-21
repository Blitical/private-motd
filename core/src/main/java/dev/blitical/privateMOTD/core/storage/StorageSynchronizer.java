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

package dev.blitical.privateMOTD.core.storage;

import dev.blitical.privateMOTD.core.address.KnownAddressRegistry;
import dev.blitical.privateMOTD.core.config.ProfileSelector;
import dev.blitical.privateMOTD.core.player.PlayerDirectory;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Loads the stored data, retries whatever failed and picks up what other servers changed in a shared storage. Run it every few seconds on the
 * storage executor, and once while enabling.
 */
public final class StorageSynchronizer implements Runnable {

    private final boolean shared;
    private final @NotNull KnownAddressRegistry knownAddresses;
    private final @NotNull PlayerDirectory players;
    private final @NotNull ProfileSelector profiles;
    private final @NotNull Logger logger;
    private boolean profileFailing;

    /**
     * @param shared whether other servers may use the same storage
     */
    public StorageSynchronizer(boolean shared, @NotNull KnownAddressRegistry knownAddresses,
            @NotNull PlayerDirectory players, @NotNull ProfileSelector profiles, @NotNull Logger logger) {
        this.shared = shared;
        this.knownAddresses = Objects.requireNonNull(knownAddresses, "knownAddresses");
        this.players = Objects.requireNonNull(players, "players");
        this.profiles = Objects.requireNonNull(profiles, "profiles");
        this.logger = Objects.requireNonNull(logger, "logger");
    }

    @Override
    public void run() {
        knownAddresses.sync().synchronize(shared);
        players.sync().synchronize(shared);
        try {
            profiles.synchronize(shared);
            profileFailing = false;
        } catch (StorageException | RuntimeException exception) {
            logger.log(profileFailing ? Level.FINE : Level.WARNING,
                    "Could not read the saved profile; retrying every few seconds", exception);
            profileFailing = true;
        }
    }
}
