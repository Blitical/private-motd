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

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;

/**
 * Hands the handshake of the connection being processed to server events that fire on the same thread, such as
 * the ping event on network threads.
 */
public final class ConnectionContext {

    private final @NotNull ThreadLocal<ConnectionInfo> current = new ThreadLocal<>();

    public void run(@NotNull ConnectionInfo info, @NotNull Runnable task) {
        Objects.requireNonNull(info, "info");
        ConnectionInfo previous = current.get();
        current.set(info);
        try {
            task.run();
        } finally {
            if (previous == null) {
                current.remove();
            } else {
                current.set(previous);
            }
        }
    }

    public @Nullable ConnectionInfo current() {
        return current.get();
    }
}
