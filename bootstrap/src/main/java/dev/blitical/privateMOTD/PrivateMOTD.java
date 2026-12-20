package dev.blitical.privateMOTD;

import dev.blitical.privateMOTD.core.MinecraftVersion;
import org.bukkit.plugin.java.JavaPlugin;

public final class PrivateMOTD extends JavaPlugin {

    @Override
    public void onEnable() {
        MinecraftVersion serverVersion = MinecraftVersion.parse(getServer().getBukkitVersion());
        getLogger().info("Enabled for Minecraft " + serverVersion);
    }
}
