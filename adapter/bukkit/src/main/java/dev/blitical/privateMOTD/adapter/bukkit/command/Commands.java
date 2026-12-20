package dev.blitical.privateMOTD.adapter.bukkit.command;

import dev.blitical.privateMOTD.adapter.bukkit.command.subcommand.CheckSubcommand;
import dev.blitical.privateMOTD.adapter.bukkit.command.subcommand.HelpSubcommand;
import dev.blitical.privateMOTD.adapter.bukkit.command.subcommand.ManualTrustAction;
import dev.blitical.privateMOTD.adapter.bukkit.command.subcommand.ManualTrustSubcommand;
import dev.blitical.privateMOTD.adapter.bukkit.command.subcommand.ProfileSubcommand;
import dev.blitical.privateMOTD.adapter.bukkit.command.subcommand.ProfilesSubcommand;
import dev.blitical.privateMOTD.adapter.bukkit.command.subcommand.ReloadSubcommand;
import dev.blitical.privateMOTD.adapter.bukkit.command.subcommand.StatusSubcommand;
import dev.blitical.privateMOTD.core.PrivateMotdServices;
import org.bukkit.command.PluginCommand;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;

public final class Commands {

    private Commands() {
    }

    /**
     * Registers {@code /privatemotd} with every subcommand on the command declared in plugin.yml.
     */
    public static void register(@NotNull PluginCommand command, @NotNull PrivateMotdServices services,
            @NotNull String version, @NotNull String platform) {
        Objects.requireNonNull(command, "command");
        Objects.requireNonNull(services, "services");

        PrivateMotdCommand executor = new PrivateMotdCommand(new Messenger(services));
        executor.register(new HelpSubcommand(executor::subcommands))
                .register(new ReloadSubcommand(services.configuration()))
                .register(new ProfileSubcommand(services.configuration(), services.profiles(), services.schedule()))
                .register(new ProfilesSubcommand(services.configuration()))
                .register(new StatusSubcommand(services, version, platform))
                .register(new CheckSubcommand(services));
        for (ManualTrustAction action : ManualTrustAction.values()) {
            executor.register(new ManualTrustSubcommand(action, services.configuration(), services.players()));
        }

        command.setExecutor(executor);
        command.setTabCompleter(executor);
    }
}
