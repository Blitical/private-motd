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

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Rewrites legacy color codes ({@code &a}, {@code &l}, {@code &#rrggbb}, {@code &x&r&r&g&g&b&b}, and the same with
 * {@code §}) into MiniMessage tags, so both formats can be mixed in one string. A color code resets earlier
 * formatting, exactly like it does in legacy text.
 */
final class LegacyCodeTranslator {

    private static final String COLOR_CODES = "0123456789abcdef";
    private static final String[] COLOR_TAGS = {
            "black", "dark_blue", "dark_green", "dark_aqua", "dark_red", "dark_purple", "gold", "gray",
            "dark_gray", "blue", "green", "aqua", "red", "light_purple", "yellow", "white"
    };
    private static final int HEX_LENGTH = 6;
    private static final int BUKKIT_HEX_LENGTH = 14;

    private LegacyCodeTranslator() {
    }

    static @NotNull String toMiniMessage(@NotNull String text) {
        if (text.indexOf('&') < 0 && text.indexOf('§') < 0) {
            return text;
        }

        StringBuilder result = new StringBuilder(text.length() + 16);
        int index = 0;
        while (index < text.length()) {
            char current = text.charAt(index);
            if ((current != '&' && current != '§') || index + 1 >= text.length()) {
                result.append(current);
                index++;
                continue;
            }

            int consumed = appendCode(text, index, result);
            if (consumed == 0) {
                result.append(current);
                index++;
            } else {
                index += consumed;
            }
        }
        return result.toString();
    }

    /**
     * @return how many characters the code at {@code start} used, or 0 when it is not a legacy code
     */
    private static int appendCode(@NotNull String text, int start, @NotNull StringBuilder result) {
        char marker = text.charAt(start);
        char code = Character.toLowerCase(text.charAt(start + 1));

        if (code == '#' && isHex(text, start + 2, HEX_LENGTH)) {
            result.append("<reset><#").append(text, start + 2, start + 2 + HEX_LENGTH).append('>');
            return 2 + HEX_LENGTH;
        }
        if (code == 'x' && isBukkitHex(text, start, marker)) {
            result.append("<reset><#");
            for (int digit = 0; digit < HEX_LENGTH; digit++) {
                result.append(text.charAt(start + 3 + digit * 2));
            }
            result.append('>');
            return BUKKIT_HEX_LENGTH;
        }

        int colorIndex = COLOR_CODES.indexOf(code);
        if (colorIndex >= 0) {
            result.append("<reset><").append(COLOR_TAGS[colorIndex]).append('>');
            return 2;
        }

        String format = formatTag(code);
        if (format == null) {
            return 0;
        }
        result.append('<').append(format).append('>');
        return 2;
    }

    private static @Nullable String formatTag(char code) {
        switch (code) {
            case 'k':
                return "obfuscated";
            case 'l':
                return "bold";
            case 'm':
                return "strikethrough";
            case 'n':
                return "underlined";
            case 'o':
                return "italic";
            case 'r':
                return "reset";
            default:
                return null;
        }
    }

    private static boolean isBukkitHex(@NotNull String text, int start, char marker) {
        if (start + BUKKIT_HEX_LENGTH > text.length()) {
            return false;
        }
        for (int digit = 0; digit < HEX_LENGTH; digit++) {
            int position = start + 2 + digit * 2;
            if (text.charAt(position) != marker || !isHex(text, position + 1, 1)) {
                return false;
            }
        }
        return true;
    }

    private static boolean isHex(@NotNull String text, int start, int length) {
        if (start + length > text.length()) {
            return false;
        }
        for (int index = start; index < start + length; index++) {
            if (Character.digit(text.charAt(index), 16) < 0) {
                return false;
            }
        }
        return true;
    }
}
