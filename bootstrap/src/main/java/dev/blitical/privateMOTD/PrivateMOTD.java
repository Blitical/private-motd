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

package dev.blitical.privateMOTD;

import dev.blitical.privateMOTD.adapter.PingAdapter;
import dev.blitical.privateMOTD.adapter.bukkit.command.BukkitCommand;
import dev.blitical.privateMOTD.adapter.bukkit.config.BukkitYamlReader;
import dev.blitical.privateMOTD.adapter.bukkit.tracking.PlayerTracking;
import dev.blitical.privateMOTD.core.MinecraftVersion;
import dev.blitical.privateMOTD.core.PrivateMotdRuntime;
import dev.blitical.privateMOTD.core.PrivateMotdServices;
import dev.blitical.privateMOTD.core.command.CommandRegistry;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;

public final class PrivateMOTD extends JavaPlugin {

    private @Nullable PrivateMotdRuntime runtime;
    private @Nullable PingAdapter adapter;

    @Override
    public void onEnable() {
        MinecraftVersion serverVersion = MinecraftVersion.parse(getServer().getBukkitVersion());
        String pluginVersion = getDescription().getVersion();
        PrivateMotdRuntime started = PrivateMotdRuntime.start(getDataFolder().toPath(), new BukkitYamlReader(),
                getLogger(), pluginVersion, true, serverVersion.isAtLeast(1, 16, 0));
        runtime = started;
        PrivateMotdServices services = started.services();
        PlayerTracking.start(this, services, started.sessions());

        PingAdapter selectedAdapter = PingAdapterSelector.select(serverVersion);
        adapter = selectedAdapter;
        selectedAdapter.enable(this, services);

        PluginCommand command = Objects.requireNonNull(getCommand("privatemotd"), "plugin.yml command");
        String platform = selectedAdapter.name() + " (Minecraft " + serverVersion + ')';
        BukkitCommand.register(command, CommandRegistry.create(services, pluginVersion, platform),
                services.messages().renderer());

        getLogger().info("Using the " + platform + " adapter with the \""
                + services.configuration().activeProfile().name() + "\" profile");
    }

    @Override
    public void onDisable() {
        PingAdapter currentAdapter = adapter;
        if (currentAdapter != null) {
            currentAdapter.disable();
        }
        PrivateMotdRuntime currentRuntime = runtime;
        if (currentRuntime != null) {
            currentRuntime.close();
        }
    }
}
