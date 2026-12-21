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

package dev.blitical.privateMOTD;

import dev.blitical.privateMOTD.adapter.PingAdapter;
import dev.blitical.privateMOTD.adapter.bukkit.BukkitPingAdapter;
import dev.blitical.privateMOTD.adapter.paper.PaperPingAdapter;
import dev.blitical.privateMOTD.core.MinecraftVersion;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;

/**
 * Picks the newest adapter the server supports. Each adapter class is only referenced inside its own branch,
 * so the JVM never loads Java 21 bytecode on an older runtime.
 */
final class PingAdapterSelector {

    private static final String PAPER_PING_EVENT_CLASS =
            "com.destroystokyo.paper.event.server.PaperServerListPingEvent";

    private PingAdapterSelector() {
    }

    static @NotNull PingAdapter select(@NotNull MinecraftVersion serverVersion) {
        Objects.requireNonNull(serverVersion, "serverVersion");

        if (serverVersion.isAtLeast(1, 20, 6) && classExists(PAPER_PING_EVENT_CLASS)) {
            return new PaperPingAdapter();
        }
        return new BukkitPingAdapter();
    }

    private static boolean classExists(@NotNull String className) {
        try {
            Class.forName(className, false, PingAdapterSelector.class.getClassLoader());
            return true;
        } catch (ClassNotFoundException exception) {
            return false;
        }
    }
}
