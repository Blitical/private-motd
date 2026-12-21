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

package dev.blitical.privateMOTD.core.config.settings;

import dev.blitical.privateMOTD.core.config.ConfigException;
import dev.blitical.privateMOTD.core.config.ConfigNode;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;

/**
 * How untrusted connections are treated: the {@code network} section of config.yml.
 */
public final class NetworkSettings {

    private final @NotNull UntrustedLoginPolicy untrustedLogins;
    private final @NotNull IgnoredConnectionSettings ignoredConnections;
    private final @NotNull UsernameLookupSettings usernameLookup;

    public NetworkSettings(@NotNull UntrustedLoginPolicy untrustedLogins,
            @NotNull IgnoredConnectionSettings ignoredConnections, @NotNull UsernameLookupSettings usernameLookup) {
        this.untrustedLogins = Objects.requireNonNull(untrustedLogins, "untrustedLogins");
        this.ignoredConnections = Objects.requireNonNull(ignoredConnections, "ignoredConnections");
        this.usernameLookup = Objects.requireNonNull(usernameLookup, "usernameLookup");
    }

    public static @NotNull NetworkSettings read(@NotNull ConfigNode node) throws ConfigException {
        node.warnUnknownKeys("untrusted_logins", "ignored_connections", "username_lookup");
        return new NetworkSettings(
                node.enumValue("untrusted_logins", UntrustedLoginPolicy.class, UntrustedLoginPolicy.IGNORE),
                IgnoredConnectionSettings.read(node.section("ignored_connections")),
                UsernameLookupSettings.read(node.section("username_lookup")));
    }

    public @NotNull UntrustedLoginPolicy untrustedLogins() {
        return untrustedLogins;
    }

    public @NotNull IgnoredConnectionSettings ignoredConnections() {
        return ignoredConnections;
    }

    public @NotNull UsernameLookupSettings usernameLookup() {
        return usernameLookup;
    }
}
