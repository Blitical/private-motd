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
import org.jetbrains.annotations.NotNull;

import java.util.Collections;
import java.util.List;

public interface Subcommand {

    @NotNull String name();

    /**
     * @return the subcommand with its arguments, as shown in help and usage messages, such as "profile [name]"
     */
    @NotNull String usage();

    @NotNull MessageKey description();

    void execute(@NotNull CommandContext context);

    /**
     * @return the suggestions for the last argument in {@code context}; matching against what was typed is done
     *         by the caller
     */
    default @NotNull List<String> complete(@NotNull CommandContext context) {
        return Collections.emptyList();
    }
}
