package dev.blitical.privateMOTD.adapter.bukkit.command.subcommand;

import dev.blitical.privateMOTD.adapter.bukkit.command.CommandContext;
import dev.blitical.privateMOTD.adapter.bukkit.command.Subcommand;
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
