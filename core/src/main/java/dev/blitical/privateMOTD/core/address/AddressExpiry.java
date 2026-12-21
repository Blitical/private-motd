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

import dev.blitical.privateMOTD.core.config.ConfigurationManager;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;
import java.util.concurrent.TimeUnit;
import java.util.function.LongSupplier;

/**
 * Forgets addresses nobody has joined from within {@code trust.forget_after_days}. Run it periodically.
 */
public final class AddressExpiry implements Runnable {

    private final @NotNull ConfigurationManager configuration;
    private final @NotNull KnownAddressRegistry addresses;
    private final @NotNull LongSupplier clock;

    public AddressExpiry(@NotNull ConfigurationManager configuration, @NotNull KnownAddressRegistry addresses,
            @NotNull LongSupplier clock) {
        this.configuration = Objects.requireNonNull(configuration, "configuration");
        this.addresses = Objects.requireNonNull(addresses, "addresses");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    @Override
    public void run() {
        int days = configuration.settings().trust().forgetAfterDays();
        if (days > 0) {
            addresses.forgetOlderThan(clock.getAsLong() - TimeUnit.DAYS.toMillis(days));
        }
    }
}
