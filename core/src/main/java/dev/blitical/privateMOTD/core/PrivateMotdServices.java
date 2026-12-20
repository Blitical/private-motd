package dev.blitical.privateMOTD.core;

import dev.blitical.privateMOTD.core.address.KnownAddressRegistry;
import dev.blitical.privateMOTD.core.config.ConfigurationManager;
import dev.blitical.privateMOTD.core.config.ProfileSelector;
import dev.blitical.privateMOTD.core.message.MessageFormatter;
import dev.blitical.privateMOTD.core.storage.Storage;
import org.jetbrains.annotations.NotNull;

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

    public PrivateMotdServices(@NotNull ConfigurationManager configuration, @NotNull ProfileSelector profiles,
            @NotNull MessageFormatter messages, @NotNull Storage storage,
            @NotNull KnownAddressRegistry knownAddresses) {
        this.configuration = Objects.requireNonNull(configuration, "configuration");
        this.profiles = Objects.requireNonNull(profiles, "profiles");
        this.messages = Objects.requireNonNull(messages, "messages");
        this.storage = Objects.requireNonNull(storage, "storage");
        this.knownAddresses = Objects.requireNonNull(knownAddresses, "knownAddresses");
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
}
