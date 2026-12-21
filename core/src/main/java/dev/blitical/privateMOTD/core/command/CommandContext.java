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
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * One run of a subcommand: who ran it, the label they typed, and the arguments after the subcommand name.
 */
public final class CommandContext {

    private final @NotNull CommandSource sender;
    private final @NotNull String label;
    private final @NotNull List<String> arguments;
    private final @NotNull Messenger messenger;

    public CommandContext(@NotNull CommandSource sender, @NotNull String label, @NotNull List<String> arguments,
            @NotNull Messenger messenger) {
        this.sender = Objects.requireNonNull(sender, "sender");
        this.label = Objects.requireNonNull(label, "label");
        this.arguments = Collections.unmodifiableList(new ArrayList<>(Objects.requireNonNull(arguments, "arguments")));
        this.messenger = Objects.requireNonNull(messenger, "messenger");
    }

    public @NotNull CommandSource sender() {
        return sender;
    }

    public @NotNull List<String> arguments() {
        return arguments;
    }

    public @NotNull Messenger messenger() {
        return messenger;
    }

    public void reply(@NotNull MessageKey key, @NotNull TagResolver... placeholders) {
        TagResolver label = Placeholder.unparsed("label", this.label);
        messenger.send(sender, key, TagResolver.resolver(label, TagResolver.resolver(placeholders)));
    }

    public void replyUsage(@NotNull Subcommand subcommand) {
        reply(MessageKey.COMMAND_USAGE, Placeholder.unparsed("usage", subcommand.usage()));
    }
}
