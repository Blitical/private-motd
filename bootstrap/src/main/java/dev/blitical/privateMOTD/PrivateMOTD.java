package dev.blitical.privateMOTD;

import dev.blitical.privateMOTD.adapter.PingAdapter;
import dev.blitical.privateMOTD.core.MinecraftVersion;
import org.bukkit.plugin.java.JavaPlugin;

public final class PrivateMOTD extends JavaPlugin {

    @Override
    public void onEnable() {
        MinecraftVersion serverVersion = MinecraftVersion.parse(getServer().getBukkitVersion());
        PingAdapter adapter = PingAdapterSelector.select(serverVersion);

        adapter.enable(this);
        getLogger().info("Using the " + adapter.name() + " adapter for Minecraft " + serverVersion);
    }
}
