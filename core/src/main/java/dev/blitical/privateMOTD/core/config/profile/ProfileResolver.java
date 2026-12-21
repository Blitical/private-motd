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
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Applies {@code extends} so every resolved profile carries its inherited values.
 */
public final class ProfileResolver {

    private ProfileResolver() {
    }

    /**
     * @return the resolved profiles, in the order they were declared
     */
    public static @NotNull Map<String, Profile> resolve(@NotNull Map<String, Profile> declared)
            throws ConfigException {
        Map<String, Profile> resolved = new HashMap<>();
        for (String name : declared.keySet()) {
            resolve(name, declared, resolved, new LinkedHashSet<String>());
        }

        Map<String, Profile> ordered = new LinkedHashMap<>();
        for (String name : declared.keySet()) {
            ordered.put(name, resolved.get(name));
        }
        return Collections.unmodifiableMap(ordered);
    }

    private static @NotNull Profile resolve(@NotNull String name, @NotNull Map<String, Profile> declared,
            @NotNull Map<String, Profile> resolved, @NotNull Set<String> chain) throws ConfigException {
        Profile done = resolved.get(name);
        if (done != null) {
            return done;
        }
        if (!chain.add(name)) {
            List<String> loop = new ArrayList<>(chain);
            loop.add(name);
            throw new ConfigException(source(name), "extends",
                    "profiles extend each other in a loop: " + String.join(" -> ", loop));
        }

        Profile profile = declared.get(name);
        String parentName = profile.parentName();
        Profile result = profile;
        if (parentName != null) {
            if (!declared.containsKey(parentName)) {
                throw new ConfigException(source(name), "extends", "there is no profile named \"" + parentName
                        + "\"; found " + declared.keySet());
            }
            result = profile.inherit(resolve(parentName, declared, resolved, chain));
        }

        resolved.put(name, result);
        return result;
    }

    private static @NotNull String source(@NotNull String profileName) {
        return "profiles/" + profileName + ".yml";
    }
}
