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

package dev.blitical.privateMOTD.adapter;

import dev.blitical.privateMOTD.core.PrivateMotdServices;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;

/**
 * Bridges the core to one server API. Implementations may target newer bytecode than Java 8, so they must only be
 * instantiated after the selector has confirmed the running server supports them.
 */
public interface PingAdapter {

    @NotNull String name();

    void enable(@NotNull Plugin plugin, @NotNull PrivateMotdServices services);

    void disable();
}
