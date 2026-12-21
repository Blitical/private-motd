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

package dev.blitical.privateMOTD.core.ping;

import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.jetbrains.annotations.NotNull;

/**
 * The placeholders profile text can use: {@code <online>} and {@code <max>}.
 */
final class PingPlaceholders {

    private static final String[] TAGS = {"<online>", "<max>"};

    private PingPlaceholders() {
    }

    static boolean isUsedIn(@NotNull String text) {
        for (String tag : TAGS) {
            if (text.contains(tag)) {
                return true;
            }
        }
        return false;
    }

    static @NotNull TagResolver of(@NotNull PingRequest request) {
        return TagResolver.resolver(Placeholder.unparsed("online", String.valueOf(request.onlinePlayers())),
                Placeholder.unparsed("max", String.valueOf(request.maxPlayers())));
    }
}
