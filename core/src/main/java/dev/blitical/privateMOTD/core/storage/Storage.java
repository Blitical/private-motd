package dev.blitical.privateMOTD.core.storage;

import dev.blitical.privateMOTD.core.address.KnownAddressRepository;
import org.jetbrains.annotations.NotNull;

/**
 * Every repository of one storage backend.
 */
public interface Storage {

    @NotNull String name();

    @NotNull KnownAddressRepository knownAddresses();

    @NotNull PluginStateRepository pluginState();
}
