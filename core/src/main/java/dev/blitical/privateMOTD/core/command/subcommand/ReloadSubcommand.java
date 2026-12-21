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

package dev.blitical.privateMOTD.core.command.subcommand;

import dev.blitical.privateMOTD.core.command.CommandContext;
import dev.blitical.privateMOTD.core.command.Subcommand;
import dev.blitical.privateMOTD.core.config.ConfigurationManager;
import dev.blitical.privateMOTD.core.message.MessageKey;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;

public final class ReloadSubcommand implements Subcommand {

    private final @NotNull ConfigurationManager configuration;

    public ReloadSubcommand(@NotNull ConfigurationManager configuration) {
        this.configuration = Objects.requireNonNull(configuration, "configuration");
    }

    @Override
    public @NotNull String name() {
        return "reload";
    }

    @Override
    public @NotNull String usage() {
        return "reload";
    }

    @Override
    public @NotNull MessageKey description() {
        return MessageKey.HELP_DESCRIPTION_RELOAD;
    }

    @Override
    public void execute(@NotNull CommandContext context) {
        if (!configuration.reload()) {
            context.reply(MessageKey.RELOAD_FAILED);
            return;
        }
        context.reply(MessageKey.RELOAD_SUCCESS,
                Placeholder.unparsed("profile", configuration.activeProfile().name()));
    }
}
