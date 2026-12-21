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

package dev.blitical.privateMOTD.core.command;

import dev.blitical.privateMOTD.core.PrivateMotdServices;
import dev.blitical.privateMOTD.core.command.subcommand.CheckSubcommand;
import dev.blitical.privateMOTD.core.command.subcommand.HelpSubcommand;
import dev.blitical.privateMOTD.core.command.subcommand.ManualTrustAction;
import dev.blitical.privateMOTD.core.command.subcommand.ManualTrustSubcommand;
import dev.blitical.privateMOTD.core.command.subcommand.ProfileSubcommand;
import dev.blitical.privateMOTD.core.command.subcommand.ProfilesSubcommand;
import dev.blitical.privateMOTD.core.command.subcommand.ReloadSubcommand;
import dev.blitical.privateMOTD.core.command.subcommand.StatusSubcommand;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;

public final class CommandRegistry {

    private CommandRegistry() {
    }

    /**
     * @param version the plugin version and {@code platform} the server it runs on, both shown by the status command
     * @return {@code /privatemotd} with every subcommand
     */
    public static @NotNull CommandDispatcher create(@NotNull PrivateMotdServices services, @NotNull String version,
            @NotNull String platform) {
        Objects.requireNonNull(services, "services");

        CommandDispatcher dispatcher = new CommandDispatcher(new Messenger(services));
        dispatcher.register(new HelpSubcommand(dispatcher::subcommands))
                .register(new ReloadSubcommand(services.configuration()))
                .register(new ProfileSubcommand(services.configuration(), services.profiles(), services.schedule()))
                .register(new ProfilesSubcommand(services.configuration()))
                .register(new StatusSubcommand(services, version, platform))
                .register(new CheckSubcommand(services));
        for (ManualTrustAction action : ManualTrustAction.values()) {
            dispatcher.register(new ManualTrustSubcommand(action, services.configuration(), services.players()));
        }
        return dispatcher;
    }
}
