package dev.blitical.privateMOTD.adapter.paper;

import dev.blitical.privateMOTD.adapter.PingAdapter;
import dev.blitical.privateMOTD.core.address.KnownAddressRegistry;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;

/**
 * Paper 1.20.6 and newer, compiled for Java 21: Adventure components and the current ping API.
 */
public final class PaperPingAdapter implements PingAdapter {

    @Override
    public @NotNull String name() {
        return "Paper";
    }

    @Override
    public void enable(@NotNull Plugin plugin, @NotNull KnownAddressRegistry knownAddresses) {
    }
}
