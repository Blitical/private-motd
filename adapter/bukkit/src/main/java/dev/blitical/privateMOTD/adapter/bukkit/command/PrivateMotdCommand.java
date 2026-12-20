package dev.blitical.privateMOTD.adapter.bukkit.command;

import dev.blitical.privateMOTD.core.message.MessageKey;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.util.StringUtil;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * {@code /privatemotd}: every subcommand needs the {@value #PERMISSION} permission.
 */
public final class PrivateMotdCommand implements CommandExecutor, TabCompleter {

    public static final String PERMISSION = "privatemotd.admin";

    private final @NotNull Messenger messenger;
    private final @NotNull Map<String, Subcommand> subcommands = new LinkedHashMap<>();

    public PrivateMotdCommand(@NotNull Messenger messenger) {
        this.messenger = Objects.requireNonNull(messenger, "messenger");
    }

    public @NotNull PrivateMotdCommand register(@NotNull Subcommand subcommand) {
        subcommands.put(subcommand.name(), Objects.requireNonNull(subcommand, "subcommand"));
        return this;
    }

    public @NotNull List<Subcommand> subcommands() {
        return Collections.unmodifiableList(new ArrayList<>(subcommands.values()));
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label,
            @NotNull String[] arguments) {
        if (!sender.hasPermission(PERMISSION)) {
            messenger.send(sender, MessageKey.COMMAND_NO_PERMISSION);
            return true;
        }

        String name = arguments.length == 0 ? "help" : arguments[0].toLowerCase(Locale.ROOT);
        Subcommand subcommand = subcommands.get(name);
        CommandContext context = new CommandContext(sender, label, remaining(arguments), messenger);
        if (subcommand == null) {
            context.reply(MessageKey.COMMAND_UNKNOWN);
            return true;
        }

        subcommand.execute(context);
        return true;
    }

    @Override
    public @NotNull List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
            @NotNull String label, @NotNull String[] arguments) {
        if (!sender.hasPermission(PERMISSION) || arguments.length == 0) {
            return Collections.emptyList();
        }

        String typed = arguments[arguments.length - 1];
        if (arguments.length == 1) {
            return StringUtil.copyPartialMatches(typed, subcommands.keySet(), new ArrayList<String>());
        }

        Subcommand subcommand = subcommands.get(arguments[0].toLowerCase(Locale.ROOT));
        if (subcommand == null) {
            return Collections.emptyList();
        }
        List<String> suggestions = subcommand.complete(new CommandContext(sender, label, remaining(arguments),
                messenger));
        return StringUtil.copyPartialMatches(typed, suggestions, new ArrayList<String>());
    }

    private static @NotNull List<String> remaining(@NotNull String[] arguments) {
        return arguments.length <= 1
                ? Collections.<String>emptyList()
                : Arrays.asList(arguments).subList(1, arguments.length);
    }
}
