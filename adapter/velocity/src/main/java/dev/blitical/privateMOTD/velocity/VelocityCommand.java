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

package dev.blitical.privateMOTD.velocity;

import com.velocitypowered.api.command.SimpleCommand;
import dev.blitical.privateMOTD.core.command.CommandDispatcher;
import dev.blitical.privateMOTD.core.command.CommandSource;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Objects;

/**
 * Connects {@code /privatemotd} on the proxy to the platform-independent {@link CommandDispatcher}.
 */
final class VelocityCommand implements SimpleCommand {

    private static final String[] NOTHING_TYPED = {""};

    private final @NotNull CommandDispatcher dispatcher;

    VelocityCommand(@NotNull CommandDispatcher dispatcher) {
        this.dispatcher = Objects.requireNonNull(dispatcher, "dispatcher");
    }

    @Override
    public void execute(@NotNull Invocation invocation) {
        dispatcher.execute(source(invocation), invocation.alias(), invocation.arguments());
    }

    @Override
    public @NotNull List<String> suggest(@NotNull Invocation invocation) {
        // Velocity passes no arguments for "/pmotd ", where the subcommand names should be offered.
        String[] arguments = invocation.arguments().length == 0 ? NOTHING_TYPED : invocation.arguments();
        return dispatcher.complete(source(invocation), invocation.alias(), arguments);
    }

    private static @NotNull CommandSource source(@NotNull Invocation invocation) {
        com.velocitypowered.api.command.CommandSource source = invocation.source();
        return new CommandSource() {
            @Override
            public boolean hasPermission(@NotNull String permission) {
                return source.hasPermission(permission);
            }

            @Override
            public void sendMessage(@NotNull net.kyori.adventure.text.Component message) {
                source.sendMessage(message);
            }
        };
    }
}
