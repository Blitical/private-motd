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
import dev.blitical.privateMOTD.core.message.MessageKey;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Objects;
import java.util.function.Supplier;

public final class HelpSubcommand implements Subcommand {

    private final @NotNull Supplier<List<Subcommand>> subcommands;

    public HelpSubcommand(@NotNull Supplier<List<Subcommand>> subcommands) {
        this.subcommands = Objects.requireNonNull(subcommands, "subcommands");
    }

    @Override
    public @NotNull String name() {
        return "help";
    }

    @Override
    public @NotNull String usage() {
        return "help";
    }

    @Override
    public @NotNull MessageKey description() {
        return MessageKey.HELP_DESCRIPTION_HELP;
    }

    @Override
    public void execute(@NotNull CommandContext context) {
        context.reply(MessageKey.COMMAND_HELP_HEADER);
        for (Subcommand subcommand : subcommands.get()) {
            context.reply(MessageKey.COMMAND_HELP_ENTRY, Placeholder.unparsed("usage", subcommand.usage()),
                    Placeholder.component("description", context.messenger().component(subcommand.description())));
        }
    }
}
