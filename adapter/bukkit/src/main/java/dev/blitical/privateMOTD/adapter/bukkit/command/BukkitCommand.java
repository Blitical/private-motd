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

package dev.blitical.privateMOTD.adapter.bukkit.command;

import dev.blitical.privateMOTD.core.command.CommandDispatcher;
import dev.blitical.privateMOTD.core.text.TextRenderer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.PluginCommand;
import org.bukkit.command.TabCompleter;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Objects;

/**
 * Connects the command declared in plugin.yml to the platform-independent {@link CommandDispatcher}.
 */
public final class BukkitCommand implements CommandExecutor, TabCompleter {

    private final @NotNull CommandDispatcher dispatcher;
    private final @NotNull TextRenderer renderer;

    private BukkitCommand(@NotNull CommandDispatcher dispatcher, @NotNull TextRenderer renderer) {
        this.dispatcher = dispatcher;
        this.renderer = renderer;
    }

    public static void register(@NotNull PluginCommand command, @NotNull CommandDispatcher dispatcher,
            @NotNull TextRenderer renderer) {
        BukkitCommand bridge = new BukkitCommand(Objects.requireNonNull(dispatcher, "dispatcher"),
                Objects.requireNonNull(renderer, "renderer"));
        command.setExecutor(bridge);
        command.setTabCompleter(bridge);
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label,
            @NotNull String[] arguments) {
        dispatcher.execute(new BukkitCommandSource(sender, renderer), label, arguments);
        return true;
    }

    @Override
    public @NotNull List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command,
            @NotNull String label, @NotNull String[] arguments) {
        return dispatcher.complete(new BukkitCommandSource(sender, renderer), label, arguments);
    }
}
