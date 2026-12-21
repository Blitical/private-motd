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
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ProfileResolverTest {

    @Test
    void childOverridesOnlyWhatItSets() throws ConfigException {
        Map<String, Profile> declared = new LinkedHashMap<>();
        declared.put("base", profile("base", null, map(
                "ping", "IGNORE",
                "motd", Collections.singletonList("Base"),
                "players", map("count", "HIDDEN", "hover", Arrays.asList("a", "b")))));
        declared.put("child", profile("child", "base", map(
                "players", map("hover", Collections.emptyList()),
                "version", map("text", "Maintenance"))));

        AudienceResponse child = ProfileResolver.resolve(declared).get("child").trusted();

        assertEquals(PingMode.IGNORE, child.ping());
        List<MotdEntry> motd = child.motd();
        assertEquals("Base", motd == null ? null : motd.get(0).text());
        assertEquals(PlayerCountMode.HIDDEN, child.players().count());
        assertEquals(Collections.emptyList(), child.players().hover());
        assertEquals("Maintenance", child.version().text());
    }

    @Test
    void unsetValuesFallBackToTheServer() throws ConfigException {
        Map<String, Profile> declared = Collections.singletonMap("plain", profile("plain", null, map()));

        AudienceResponse response = ProfileResolver.resolve(declared).get("plain").trusted();

        assertEquals(PingMode.ANSWER, response.ping());
        assertNull(response.motd());
        assertNull(response.players().hover());
        assertNull(response.version().text());
    }

    @Test
    void rejectsLoopsAndMissingParents() throws ConfigException {
        Map<String, Profile> loop = new LinkedHashMap<>();
        loop.put("a", profile("a", "b", map()));
        loop.put("b", profile("b", "a", map()));
        ConfigException loopError = assertThrows(ConfigException.class, () -> ProfileResolver.resolve(loop));
        assertTrue(loopError.getMessage().contains("a -> b -> a"));

        Map<String, Profile> orphan = Collections.singletonMap("a", profile("a", "missing", map()));
        assertThrows(ConfigException.class, () -> ProfileResolver.resolve(orphan));
    }

    private static Profile profile(String name, String parent, Map<String, Object> trusted) throws ConfigException {
        Map<String, Object> document = new HashMap<>();
        if (parent != null) {
            document.put("extends", parent);
        }
        document.put("trusted", trusted);
        return Profile.read(name, ConfigNode.root(name + ".yml", document, Logger.getAnonymousLogger()));
    }

    private static Map<String, Object> map(Object... keysAndValues) {
        Map<String, Object> map = new LinkedHashMap<>();
        for (int index = 0; index < keysAndValues.length; index += 2) {
            map.put((String) keysAndValues[index], keysAndValues[index + 1]);
        }
        return map;
    }
}
