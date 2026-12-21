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

package dev.blitical.privateMOTD.core.config.profile;

import dev.blitical.privateMOTD.core.config.ConfigException;
import dev.blitical.privateMOTD.core.config.ConfigNode;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.Objects;
import java.util.regex.Pattern;

/**
 * One profiles/&lt;name&gt;.yml file: what trusted and untrusted pings see while it is active.
 */
public final class Profile {

    private static final Pattern NAME = Pattern.compile("[a-z0-9_-]+");

    private final @NotNull String name;
    private final @Nullable String parentName;
    private final @NotNull AudienceResponse trusted;
    private final @NotNull AudienceResponse untrusted;

    public Profile(@NotNull String name, @Nullable String parentName, @NotNull AudienceResponse trusted,
            @NotNull AudienceResponse untrusted) {
        this.name = Objects.requireNonNull(name, "name");
        this.parentName = parentName;
        this.trusted = Objects.requireNonNull(trusted, "trusted");
        this.untrusted = Objects.requireNonNull(untrusted, "untrusted");
    }

    public static @NotNull Profile read(@NotNull String name, @NotNull ConfigNode node) throws ConfigException {
        if (!NAME.matcher(name).matches()) {
            throw node.error("", "profile file names may only use lowercase letters, digits, '-' and '_'");
        }

        node.warnUnknownKeys("extends", "trusted", "untrusted");
        return new Profile(name, node.optionalString("extends"), AudienceResponse.read(node.section("trusted")),
                AudienceResponse.read(node.section("untrusted")));
    }

    @NotNull Profile inherit(@NotNull Profile parent) {
        return new Profile(name, parentName, trusted.inherit(parent.trusted), untrusted.inherit(parent.untrusted));
    }

    public @NotNull String name() {
        return name;
    }

    public @Nullable String parentName() {
        return parentName;
    }

    public @NotNull AudienceResponse trusted() {
        return trusted;
    }

    public @NotNull AudienceResponse untrusted() {
        return untrusted;
    }
}
