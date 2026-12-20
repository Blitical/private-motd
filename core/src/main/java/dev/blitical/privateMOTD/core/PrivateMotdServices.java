package dev.blitical.privateMOTD.core;

import dev.blitical.privateMOTD.core.address.KnownAddressRegistry;
import dev.blitical.privateMOTD.core.config.ConfigurationManager;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;

/**
 * The core services an adapter works with, handed over as one object so adding a service never changes the
 * adapter contract.
 */
public final class PrivateMotdServices {

    private final @NotNull ConfigurationManager configuration;
    private final @NotNull KnownAddressRegistry knownAddresses;

    public PrivateMotdServices(@NotNull ConfigurationManager configuration,
            @NotNull KnownAddressRegistry knownAddresses) {
        this.configuration = Objects.requireNonNull(configuration, "configuration");
        this.knownAddresses = Objects.requireNonNull(knownAddresses, "knownAddresses");
    }

    public @NotNull ConfigurationManager configuration() {
        return configuration;
    }

    public @NotNull KnownAddressRegistry knownAddresses() {
        return knownAddresses;
    }
}
