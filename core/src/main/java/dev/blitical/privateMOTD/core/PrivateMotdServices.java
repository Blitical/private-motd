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

package dev.blitical.privateMOTD.core;

import dev.blitical.privateMOTD.core.address.KnownAddressRegistry;
import dev.blitical.privateMOTD.core.condition.ProfileSchedule;
import dev.blitical.privateMOTD.core.config.ConfigurationManager;
import dev.blitical.privateMOTD.core.config.ProfileSelector;
import dev.blitical.privateMOTD.core.login.LoginFilter;
import dev.blitical.privateMOTD.core.message.MessageFormatter;
import dev.blitical.privateMOTD.core.ping.ConnectionContext;
import dev.blitical.privateMOTD.core.ping.PingPlanner;
import dev.blitical.privateMOTD.core.player.PlayerDirectory;
import dev.blitical.privateMOTD.core.storage.Storage;
import dev.blitical.privateMOTD.core.trust.ServerAccess;
import dev.blitical.privateMOTD.core.trust.TrustEvaluator;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;

/**
 * The core services an adapter works with, handed over as one object so adding a service never changes the
 * adapter contract.
 */
public final class PrivateMotdServices {

    private final @NotNull ConfigurationManager configuration;
    private final @NotNull ProfileSelector profiles;
    private final @NotNull MessageFormatter messages;
    private final @NotNull Storage storage;
    private final @NotNull KnownAddressRegistry knownAddresses;
    private final @NotNull PlayerDirectory players;
    private final @NotNull ServerAccess serverAccess;
    private final @NotNull TrustEvaluator trust;
    private final @NotNull ProfileSchedule schedule;
    private final @NotNull PingPlanner pings;
    private final @NotNull LoginFilter logins;
    private final @NotNull ConnectionContext connections = new ConnectionContext();

    private PrivateMotdServices(@NotNull Builder builder) {
        this.configuration = Objects.requireNonNull(builder.configuration, "configuration");
        this.profiles = Objects.requireNonNull(builder.profiles, "profiles");
        this.messages = Objects.requireNonNull(builder.messages, "messages");
        this.storage = Objects.requireNonNull(builder.storage, "storage");
        this.knownAddresses = Objects.requireNonNull(builder.knownAddresses, "knownAddresses");
        this.players = Objects.requireNonNull(builder.players, "players");
        this.serverAccess = Objects.requireNonNull(builder.serverAccess, "serverAccess");
        this.trust = Objects.requireNonNull(builder.trust, "trust");
        this.schedule = Objects.requireNonNull(builder.schedule, "schedule");
        this.pings = Objects.requireNonNull(builder.pings, "pings");
        this.logins = Objects.requireNonNull(builder.logins, "logins");
    }

    public static @NotNull Builder builder() {
        return new Builder();
    }

    public @NotNull ConfigurationManager configuration() {
        return configuration;
    }

    public @NotNull ProfileSelector profiles() {
        return profiles;
    }

    public @NotNull MessageFormatter messages() {
        return messages;
    }

    public @NotNull Storage storage() {
        return storage;
    }

    public @NotNull KnownAddressRegistry knownAddresses() {
        return knownAddresses;
    }

    public @NotNull PlayerDirectory players() {
        return players;
    }

    public @NotNull ServerAccess serverAccess() {
        return serverAccess;
    }

    public @NotNull TrustEvaluator trust() {
        return trust;
    }

    public @NotNull ProfileSchedule schedule() {
        return schedule;
    }

    public @NotNull PingPlanner pings() {
        return pings;
    }

    public @NotNull LoginFilter logins() {
        return logins;
    }

    /**
     * @return the handshake of the connection the current network thread is processing
     */
    public @NotNull ConnectionContext connections() {
        return connections;
    }

    public static final class Builder {

        private @Nullable ConfigurationManager configuration;
        private @Nullable ProfileSelector profiles;
        private @Nullable MessageFormatter messages;
        private @Nullable Storage storage;
        private @Nullable KnownAddressRegistry knownAddresses;
        private @Nullable PlayerDirectory players;
        private @Nullable ServerAccess serverAccess;
        private @Nullable TrustEvaluator trust;
        private @Nullable ProfileSchedule schedule;
        private @Nullable PingPlanner pings;
        private @Nullable LoginFilter logins;

        private Builder() {
        }

        public @NotNull Builder configuration(@NotNull ConfigurationManager configuration) {
            this.configuration = configuration;
            return this;
        }

        public @NotNull Builder profiles(@NotNull ProfileSelector profiles) {
            this.profiles = profiles;
            return this;
        }

        public @NotNull Builder messages(@NotNull MessageFormatter messages) {
            this.messages = messages;
            return this;
        }

        public @NotNull Builder storage(@NotNull Storage storage) {
            this.storage = storage;
            return this;
        }

        public @NotNull Builder knownAddresses(@NotNull KnownAddressRegistry knownAddresses) {
            this.knownAddresses = knownAddresses;
            return this;
        }

        public @NotNull Builder players(@NotNull PlayerDirectory players) {
            this.players = players;
            return this;
        }

        public @NotNull Builder serverAccess(@NotNull ServerAccess serverAccess) {
            this.serverAccess = serverAccess;
            return this;
        }

        public @NotNull Builder trust(@NotNull TrustEvaluator trust) {
            this.trust = trust;
            return this;
        }

        public @NotNull Builder schedule(@NotNull ProfileSchedule schedule) {
            this.schedule = schedule;
            return this;
        }

        public @NotNull Builder pings(@NotNull PingPlanner pings) {
            this.pings = pings;
            return this;
        }

        public @NotNull Builder logins(@NotNull LoginFilter logins) {
            this.logins = logins;
            return this;
        }

        public @NotNull PrivateMotdServices build() {
            return new PrivateMotdServices(this);
        }
    }
}
