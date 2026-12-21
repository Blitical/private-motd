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

import dev.blitical.privateMOTD.core.command.CommandSource;
import dev.blitical.privateMOTD.core.text.TextRenderer;
import net.kyori.adventure.text.Component;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;

/**
 * Sends messages as {@code §} strings, one per line, which every server version accepts.
 */
final class BukkitCommandSource implements CommandSource {

    private final @NotNull CommandSender sender;
    private final @NotNull TextRenderer renderer;

    BukkitCommandSource(@NotNull CommandSender sender, @NotNull TextRenderer renderer) {
        this.sender = Objects.requireNonNull(sender, "sender");
        this.renderer = Objects.requireNonNull(renderer, "renderer");
    }

    @Override
    public boolean hasPermission(@NotNull String permission) {
        return sender.hasPermission(permission);
    }

    @Override
    public void sendMessage(@NotNull Component message) {
        for (String line : renderer.legacy(message).split("\n", -1)) {
            sender.sendMessage(line);
        }
    }
}
