package dev.blitical.privateMOTD.adapter.bukkit;

import dev.blitical.privateMOTD.adapter.PingAdapter;
import dev.blitical.privateMOTD.core.PrivateMotdServices;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;

/**
 * Every Bukkit-based server from 1.8.8 that is not Paper 1.20.6+, built only on {@code ServerListPingEvent}.
 */
public final class BukkitPingAdapter implements PingAdapter {

    @Override
    public @NotNull String name() {
        return "Bukkit";
    }

    @Override
    public void enable(@NotNull Plugin plugin, @NotNull PrivateMotdServices services) {
        BukkitPingListener listener = new BukkitPingListener(services.pings(), services.messages().renderer());
        plugin.getServer().getPluginManager().registerEvents(listener, plugin);
    }
}
