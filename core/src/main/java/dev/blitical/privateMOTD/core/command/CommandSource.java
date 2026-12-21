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

import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.NotNull;

/**
 * Whoever runs a command, on any platform.
 */
public interface CommandSource {

    boolean hasPermission(@NotNull String permission);

    /**
     * @param message the message, which may span several lines
     */
    void sendMessage(@NotNull Component message);
}
