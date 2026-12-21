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
import dev.blitical.privateMOTD.core.config.profile.Profile;
import dev.blitical.privateMOTD.core.message.MessageKey;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;

public final class StatusSubcommand implements Subcommand {

    private final @NotNull PrivateMotdServices services;
    private final @NotNull String version;
    private final @NotNull String platform;

    public StatusSubcommand(@NotNull PrivateMotdServices services, @NotNull String version,
            @NotNull String platform) {
        this.services = Objects.requireNonNull(services, "services");
        this.version = Objects.requireNonNull(version, "version");
        this.platform = Objects.requireNonNull(platform, "platform");
    }

    @Override
    public @NotNull String name() {
        return "status";
    }

    @Override
    public @NotNull String usage() {
        return "status";
    }

    @Override
    public @NotNull MessageKey description() {
        return MessageKey.HELP_DESCRIPTION_STATUS;
    }

    @Override
    public void execute(@NotNull CommandContext context) {
        context.reply(MessageKey.STATUS_HEADER, Placeholder.unparsed("version", version),
                Placeholder.unparsed("platform", platform));
        context.reply(MessageKey.STATUS_PROFILE,
                Placeholder.unparsed("profile", services.configuration().activeProfile().name()));
        Profile scheduled = services.schedule().scheduled(services.schedule().context());
        if (scheduled != null) {
            context.reply(MessageKey.STATUS_SCHEDULED_PROFILE, Placeholder.unparsed("scheduled", scheduled.name()));
        }
        context.reply(MessageKey.STATUS_STORAGE, Placeholder.unparsed("storage", services.storage().name()));
        context.reply(MessageKey.STATUS_RECORDS,
                Placeholder.unparsed("players", String.valueOf(services.players().size())),
                Placeholder.unparsed("addresses", String.valueOf(services.knownAddresses().size())));
    }
}
