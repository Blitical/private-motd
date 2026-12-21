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

import dev.blitical.privateMOTD.core.PrivateMotdServices;
import dev.blitical.privateMOTD.core.message.MessageKey;
import dev.blitical.privateMOTD.core.message.Messages;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Objects;

/**
 * Sends messages from messages.yml, always read from the configuration currently loaded.
 */
public final class Messenger {

    private final @NotNull PrivateMotdServices services;

    public Messenger(@NotNull PrivateMotdServices services) {
        this.services = Objects.requireNonNull(services, "services");
    }

    public void send(@NotNull CommandSource receiver, @NotNull MessageKey key, @NotNull TagResolver... placeholders) {
        receiver.sendMessage(services.messages().message(messages(), key, placeholders));
    }

    public @NotNull Component component(@NotNull MessageKey key, @NotNull TagResolver... placeholders) {
        return services.messages().component(messages(), key, placeholders);
    }

    public @NotNull TagResolver joined(@NotNull String name, @NotNull List<Component> parts,
            @NotNull MessageKey separator) {
        return services.messages().joined(name, parts, component(separator));
    }

    private @NotNull Messages messages() {
        return services.configuration().configuration().messages();
    }
}
