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

package dev.blitical.privateMOTD.core.message;

import dev.blitical.privateMOTD.core.text.TextRenderer;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.JoinConfiguration;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.Objects;

/**
 * Renders messages into {@code §} lines ready to send. {@code <prefix>} works in every message.
 */
public final class MessageFormatter {

    private final @NotNull TextRenderer renderer;

    public MessageFormatter(@NotNull TextRenderer renderer) {
        this.renderer = Objects.requireNonNull(renderer, "renderer");
    }

    /**
     * Renders a complete message, with {@code <prefix>} available. Messages written as lists keep their line breaks.
     */
    public @NotNull Component message(@NotNull Messages messages, @NotNull MessageKey key,
            @NotNull TagResolver... placeholders) {
        TagResolver resolver = TagResolver.resolver(Placeholder.parsed("prefix", messages.get(MessageKey.PREFIX)),
                TagResolver.resolver(placeholders));
        return renderer.parse(messages.get(key), resolver);
    }

    /**
     * Renders a message as a component to embed in another message, such as one entry of a list.
     */
    public @NotNull Component component(@NotNull Messages messages, @NotNull MessageKey key,
            @NotNull TagResolver... placeholders) {
        return renderer.parse(messages.get(key), placeholders);
    }

    public @NotNull TagResolver joined(@NotNull String name, @NotNull List<Component> parts,
            @NotNull Component separator) {
        return Placeholder.component(name, Component.join(JoinConfiguration.separator(separator), parts));
    }

    public @NotNull TextRenderer renderer() {
        return renderer;
    }
}
