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

package dev.blitical.privateMOTD.core.text;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;

/**
 * Turns configured text (MiniMessage, legacy color codes, or both) into components and {@code §} strings. Text
 * reaches the server API only as strings, so the relocated Adventure copy never meets the server's own.
 */
public final class TextRenderer {

    private static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.legacySection();
    private static final LegacyComponentSerializer LEGACY_HEX = LegacyComponentSerializer.builder()
            .character(LegacyComponentSerializer.SECTION_CHAR)
            .hexColors()
            .useUnusualXRepeatedCharacterHexFormat()
            .build();

    private static final int FIRST_HEX_COLOR_PROTOCOL = 735;

    private final @NotNull MiniMessage miniMessage = MiniMessage.miniMessage();
    private final boolean hexColors;

    /**
     * @param hexColors whether the server understands hex colors in {@code §} strings (1.16+); without them, hex
     *         colors are rounded to the nearest of the 16 legacy colors
     */
    public TextRenderer(boolean hexColors) {
        this.hexColors = hexColors;
    }

    public @NotNull Component parse(@NotNull String text, @NotNull TagResolver... placeholders) {
        Objects.requireNonNull(text, "text");
        return miniMessage.deserialize(LegacyCodeTranslator.toMiniMessage(text), placeholders);
    }

    public @NotNull String legacy(@NotNull String text, @NotNull TagResolver... placeholders) {
        return legacy(parse(text, placeholders));
    }

    public @NotNull String legacy(@NotNull Component component) {
        return (hexColors ? LEGACY_HEX : LEGACY).serialize(component);
    }

    /**
     * Serializes for one client, rounding hex colors for those from before 1.16.
     *
     * @param clientProtocol the client's protocol version, or a negative number when it did not tell
     */
    public @NotNull String legacy(@NotNull Component component, int clientProtocol) {
        boolean outdated = clientProtocol >= 0 && clientProtocol < FIRST_HEX_COLOR_PROTOCOL;
        return outdated ? LEGACY.serialize(component) : legacy(component);
    }

    /**
     * Serializes without hex colors, for places that never support them, such as player names in the hover list.
     */
    public @NotNull String legacyWithoutHex(@NotNull String text) {
        return LEGACY.serialize(parse(text));
    }

    /**
     * Escapes text from players or the server so it is shown literally rather than parsed as tags.
     */
    public @NotNull String escape(@NotNull String text) {
        return miniMessage.escapeTags(text);
    }
}
