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
import dev.blitical.privateMOTD.core.condition.ProfileSchedule;
import dev.blitical.privateMOTD.core.config.ConfigurationManager;
import dev.blitical.privateMOTD.core.config.ProfileSelector;
import dev.blitical.privateMOTD.core.config.profile.Profile;
import dev.blitical.privateMOTD.core.message.MessageKey;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

public final class ProfileSubcommand implements Subcommand {

    private final @NotNull ConfigurationManager configuration;
    private final @NotNull ProfileSelector profiles;
    private final @NotNull ProfileSchedule schedule;

    public ProfileSubcommand(@NotNull ConfigurationManager configuration, @NotNull ProfileSelector profiles,
            @NotNull ProfileSchedule schedule) {
        this.configuration = Objects.requireNonNull(configuration, "configuration");
        this.profiles = Objects.requireNonNull(profiles, "profiles");
        this.schedule = Objects.requireNonNull(schedule, "schedule");
    }

    @Override
    public @NotNull String name() {
        return "profile";
    }

    @Override
    public @NotNull String usage() {
        return "profile [name]";
    }

    @Override
    public @NotNull MessageKey description() {
        return MessageKey.HELP_DESCRIPTION_PROFILE;
    }

    @Override
    public void execute(@NotNull CommandContext context) {
        if (context.arguments().isEmpty()) {
            context.reply(MessageKey.PROFILE_CURRENT,
                    Placeholder.unparsed("profile", configuration.activeProfile().name()));
            replyIfScheduled(context);
            return;
        }
        if (context.arguments().size() > 1) {
            context.replyUsage(this);
            return;
        }

        String name = context.arguments().get(0).toLowerCase(Locale.ROOT);
        switch (profiles.select(name)) {
            case SWITCHED:
                context.reply(MessageKey.PROFILE_SWITCHED, Placeholder.unparsed("profile", name));
                replyIfScheduled(context);
                break;
            case ALREADY_ACTIVE:
                context.reply(MessageKey.PROFILE_ALREADY_ACTIVE, Placeholder.unparsed("profile", name));
                break;
            default:
                context.reply(MessageKey.PROFILE_UNKNOWN, Placeholder.unparsed("profile", name));
                break;
        }
    }

    private void replyIfScheduled(@NotNull CommandContext context) {
        Profile scheduled = schedule.scheduled(schedule.context());
        if (scheduled != null) {
            context.reply(MessageKey.PROFILE_SCHEDULED, Placeholder.unparsed("scheduled", scheduled.name()));
        }
    }

    @Override
    public @NotNull List<String> complete(@NotNull CommandContext context) {
        if (context.arguments().size() != 1) {
            return Collections.emptyList();
        }
        return new ArrayList<>(configuration.configuration().profileNames());
    }
}
