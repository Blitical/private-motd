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

package dev.blitical.privateMOTD.core.login;

import org.jetbrains.annotations.NotNull;

import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Finds the UUID of the account that currently has a username.
 */
public interface UsernameLookup {

    /**
     * How long a login waits for its lookup. Answers after that only help later logins.
     */
    long DEADLINE_SECONDS = 5;

    /**
     * @return whether lookups are turned on in the config
     */
    boolean enabled();

    /**
     * @return a future completing with the account's UUID, or with {@code null} when there is no such account, the
     *         lookup limit is reached or the lookup failed; it never completes exceptionally
     */
    @NotNull CompletableFuture<UUID> lookup(@NotNull String name);
}
