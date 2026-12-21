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
import dev.blitical.privateMOTD.core.PrivateMotdServices;
import dev.blitical.privateMOTD.core.config.settings.trust.AddressRange;
import dev.blitical.privateMOTD.core.message.MessageKey;
import dev.blitical.privateMOTD.core.player.PlayerRecord;
import dev.blitical.privateMOTD.core.trust.TrustDecision;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.jetbrains.annotations.NotNull;

import java.net.InetAddress;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Objects;

public final class CheckSubcommand implements Subcommand {

    private final @NotNull PrivateMotdServices services;

    public CheckSubcommand(@NotNull PrivateMotdServices services) {
        this.services = Objects.requireNonNull(services, "services");
    }

    @Override
    public @NotNull String name() {
        return "check";
    }

    @Override
    public @NotNull String usage() {
        return "check <player|address>";
    }

    @Override
    public @NotNull MessageKey description() {
        return MessageKey.HELP_DESCRIPTION_CHECK;
    }

    @Override
    public void execute(@NotNull CommandContext context) {
        if (context.arguments().size() != 1) {
            context.replyUsage(this);
            return;
        }

        String input = context.arguments().get(0);
        // Player names never contain dots or colons, so those can only be addresses.
        if (input.indexOf('.') >= 0 || input.indexOf(':') >= 0) {
            checkAddress(context, input);
        } else {
            checkPlayer(context, input);
        }
    }

    @Override
    public @NotNull List<String> complete(@NotNull CommandContext context) {
        return context.arguments().size() == 1 ? services.players().names() : Collections.<String>emptyList();
    }

    private void checkAddress(@NotNull CommandContext context, @NotNull String input) {
        InetAddress address;
        try {
            address = AddressRange.parseLiteral(input);
        } catch (IllegalArgumentException exception) {
            context.reply(MessageKey.CHECK_INVALID_ADDRESS, Placeholder.unparsed("input", input));
            return;
        }

        TrustDecision decision = services.trust().evaluate(address, null);
        context.reply(MessageKey.CHECK_ADDRESS, Placeholder.unparsed("address", address.getHostAddress()),
                TrustExplanation.of(context.messenger(), decision));
    }

    private void checkPlayer(@NotNull CommandContext context, @NotNull String input) {
        PlayerRecord record = services.players().find(input);
        if (record == null) {
            context.reply(MessageKey.TRUST_UNKNOWN_PLAYER, Placeholder.unparsed("player", input));
            return;
        }

        context.reply(MessageKey.CHECK_PLAYER, Placeholder.unparsed("player", record.name()),
                TrustExplanation.of(context.messenger(), services.trust().evaluatePlayer(record.id())));

        List<Map.Entry<String, Long>> addresses =
                new ArrayList<>(services.knownAddresses().addressesOf(record.id()).entrySet());
        if (addresses.isEmpty()) {
            context.reply(MessageKey.CHECK_NO_ADDRESSES);
            return;
        }

        addresses.sort((first, second) -> Long.compare(second.getValue(), first.getValue()));
        long now = System.currentTimeMillis();
        for (Map.Entry<String, Long> address : addresses) {
            context.reply(MessageKey.CHECK_PLAYER_ADDRESS, Placeholder.unparsed("address", address.getKey()),
                    Placeholder.unparsed("age", TrustExplanation.age(now - address.getValue())));
        }
    }
}
