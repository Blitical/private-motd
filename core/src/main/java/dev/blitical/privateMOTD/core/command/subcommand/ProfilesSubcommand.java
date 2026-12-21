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
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

public final class ProfilesSubcommand implements Subcommand {

    private final @NotNull ConfigurationManager configuration;

    public ProfilesSubcommand(@NotNull ConfigurationManager configuration) {
        this.configuration = Objects.requireNonNull(configuration, "configuration");
    }

    @Override
    public @NotNull String name() {
        return "profiles";
    }

    @Override
    public @NotNull String usage() {
        return "profiles";
    }

    @Override
    public @NotNull MessageKey description() {
        return MessageKey.HELP_DESCRIPTION_PROFILES;
    }

    @Override
    public void execute(@NotNull CommandContext context) {
        String active = configuration.activeProfile().name();
        List<Component> entries = new ArrayList<>();
        for (String profile : configuration.configuration().profileNames()) {
            MessageKey entry = profile.equals(active) ? MessageKey.PROFILE_LIST_ACTIVE_ENTRY
                    : MessageKey.PROFILE_LIST_ENTRY;
            entries.add(context.messenger().component(entry, Placeholder.unparsed("profile", profile)));
        }
        context.reply(MessageKey.PROFILE_LIST,
                context.messenger().joined("profiles", entries, MessageKey.PROFILE_LIST_SEPARATOR));
    }
}
