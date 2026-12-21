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
import dev.blitical.privateMOTD.core.player.PlayerDirectory;
import dev.blitical.privateMOTD.core.player.PlayerRecord;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.jetbrains.annotations.NotNull;

import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * {@code trust}, {@code untrust}, {@code deny} and {@code undeny}: one subcommand per {@link ManualTrustAction}.
 */
public final class ManualTrustSubcommand implements Subcommand {

    private final @NotNull ManualTrustAction action;
    private final @NotNull ConfigurationManager configuration;
    private final @NotNull PlayerDirectory players;

    public ManualTrustSubcommand(@NotNull ManualTrustAction action, @NotNull ConfigurationManager configuration,
            @NotNull PlayerDirectory players) {
        this.action = Objects.requireNonNull(action, "action");
        this.configuration = Objects.requireNonNull(configuration, "configuration");
        this.players = Objects.requireNonNull(players, "players");
    }

    @Override
    public @NotNull String name() {
        return action.command();
    }

    @Override
    public @NotNull String usage() {
        return action.command() + " <player>";
    }

    @Override
    public @NotNull MessageKey description() {
        return action.description();
    }

    @Override
    public void execute(@NotNull CommandContext context) {
        if (context.arguments().size() != 1) {
            context.replyUsage(this);
            return;
        }

        String input = context.arguments().get(0);
        PlayerRecord record = players.find(input);
        if (record == null || !action.apply(players, record.id())) {
            context.reply(MessageKey.TRUST_UNKNOWN_PLAYER, Placeholder.unparsed("player", input));
            return;
        }

        context.reply(action.success(), Placeholder.unparsed("player", record.name()));
        if (!action.settingEnabled(configuration.settings().trust())) {
            context.reply(MessageKey.TRUST_SETTING_DISABLED, Placeholder.unparsed("setting", action.setting()));
        }
    }

    @Override
    public @NotNull List<String> complete(@NotNull CommandContext context) {
        return context.arguments().size() == 1 ? players.names() : Collections.<String>emptyList();
    }
}
