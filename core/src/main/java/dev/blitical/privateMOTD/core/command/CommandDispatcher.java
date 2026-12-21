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

import dev.blitical.privateMOTD.core.message.MessageKey;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * {@code /privatemotd}: shows everyone the credits when run on its own, and otherwise checks the permission and hands
 * the arguments to the named subcommand. Platform bridges call {@link #execute} and {@link #complete}.
 */
public final class CommandDispatcher {

    public static final String PERMISSION = "privatemotd.admin";

    private final @NotNull Messenger messenger;
    private final @NotNull Map<String, Subcommand> subcommands = new LinkedHashMap<>();

    public CommandDispatcher(@NotNull Messenger messenger) {
        this.messenger = Objects.requireNonNull(messenger, "messenger");
    }

    public @NotNull CommandDispatcher register(@NotNull Subcommand subcommand) {
        subcommands.put(subcommand.name(), Objects.requireNonNull(subcommand, "subcommand"));
        return this;
    }

    public @NotNull List<Subcommand> subcommands() {
        return Collections.unmodifiableList(new ArrayList<>(subcommands.values()));
    }

    /**
     * @param label the command name as typed, such as "pmotd"
     */
    public void execute(@NotNull CommandSource source, @NotNull String label, @NotNull String[] arguments) {
        if (arguments.length == 0) {
            messenger.send(source, MessageKey.COMMAND_CREDITS);
            return;
        }
        if (!source.hasPermission(PERMISSION)) {
            messenger.send(source, MessageKey.COMMAND_NO_PERMISSION);
            return;
        }

        Subcommand subcommand = subcommands.get(arguments[0].toLowerCase(Locale.ROOT));
        CommandContext context = new CommandContext(source, label, remaining(arguments), messenger);
        if (subcommand == null) {
            context.reply(MessageKey.COMMAND_UNKNOWN);
            return;
        }
        subcommand.execute(context);
    }

    /**
     * @return the suggestions for the last argument that start with what has been typed of it
     */
    public @NotNull List<String> complete(@NotNull CommandSource source, @NotNull String label,
            @NotNull String[] arguments) {
        if (!source.hasPermission(PERMISSION) || arguments.length == 0) {
            return Collections.emptyList();
        }

        String typed = arguments[arguments.length - 1];
        if (arguments.length == 1) {
            return startingWith(typed, subcommands.keySet());
        }

        Subcommand subcommand = subcommands.get(arguments[0].toLowerCase(Locale.ROOT));
        if (subcommand == null) {
            return Collections.emptyList();
        }
        CommandContext context = new CommandContext(source, label, remaining(arguments), messenger);
        return startingWith(typed, subcommand.complete(context));
    }

    private static @NotNull List<String> startingWith(@NotNull String typed, @NotNull Collection<String> options) {
        String prefix = typed.toLowerCase(Locale.ROOT);
        List<String> matches = new ArrayList<>();
        for (String option : options) {
            if (option.toLowerCase(Locale.ROOT).startsWith(prefix)) {
                matches.add(option);
            }
        }
        return matches;
    }

    private static @NotNull List<String> remaining(@NotNull String[] arguments) {
        return arguments.length <= 1
                ? Collections.<String>emptyList()
                : Arrays.asList(arguments).subList(1, arguments.length);
    }
}
