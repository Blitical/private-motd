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

package dev.blitical.privateMOTD.core.message;

import org.junit.jupiter.api.Test;
import org.yaml.snakeyaml.Yaml;

import java.io.IOException;
import java.io.InputStream;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/**
 * The bundled messages.yml documents every message, so it must list each one with its built-in default.
 */
class MessagesTest {

    @Test
    void bundledFileMatchesTheBuiltInDefaults() throws IOException {
        Map<String, Object> document;
        try (InputStream input = getClass().getClassLoader().getResourceAsStream("defaults/messages.yml")) {
            assertNotNull(input);
            document = new Yaml().load(input);
        }

        for (MessageKey key : MessageKey.values()) {
            assertEquals(key.defaultText(), lookup(document, key.path()), key.path());
        }
    }

    @SuppressWarnings("unchecked")
    private static Object lookup(Map<String, Object> document, String path) {
        Object current = document;
        for (String part : path.split("\\.")) {
            current = current instanceof Map ? ((Map<String, Object>) current).get(part) : null;
        }
        return current instanceof List ? String.join("\n", (List<String>) current) : current;
    }
}
