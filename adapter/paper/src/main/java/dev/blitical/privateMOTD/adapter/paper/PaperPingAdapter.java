package dev.blitical.privateMOTD.adapter.paper;

import dev.blitical.privateMOTD.adapter.PingAdapter;
import dev.blitical.privateMOTD.core.PrivateMotdServices;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;

/**
 * Paper 1.20.6 and newer, compiled for Java 21: ignores pings and sets hover lines and version text through the
 * current ping API.
 */
public final class PaperPingAdapter implements PingAdapter {

    @Override
    public @NotNull String name() {
        return "Paper";
    }

    @Override
    public void enable(@NotNull Plugin plugin, @NotNull PrivateMotdServices services) {
        PaperPingListener listener = new PaperPingListener(services.pings(), services.messages().renderer());
        plugin.getServer().getPluginManager().registerEvents(listener, plugin);
    }
}
