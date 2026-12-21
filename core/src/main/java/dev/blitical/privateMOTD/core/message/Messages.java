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

import dev.blitical.privateMOTD.core.config.ConfigException;
import dev.blitical.privateMOTD.core.config.ConfigNode;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * The texts from messages.yml. A message the file leaves out uses its built-in default, so files written for an
 * older version keep working after an update adds new messages.
 */
public final class Messages {

    private final @NotNull Map<MessageKey, String> texts;

    public Messages(@NotNull Map<MessageKey, String> texts) {
        Map<MessageKey, String> copy = new EnumMap<>(MessageKey.class);
        copy.putAll(Objects.requireNonNull(texts, "texts"));
        this.texts = Collections.unmodifiableMap(copy);
    }

    public static @NotNull Messages read(@NotNull ConfigNode root) throws ConfigException {
        warnUnknownKeys(root, "", childrenByParent());

        Map<MessageKey, String> texts = new EnumMap<>(MessageKey.class);
        for (MessageKey key : MessageKey.values()) {
            String text = read(root, key.path());
            if (text != null) {
                texts.put(key, text);
            }
        }
        return new Messages(texts);
    }

    public @NotNull String get(@NotNull MessageKey key) {
        String text = texts.get(key);
        return text == null ? key.defaultText() : text;
    }

    private static @Nullable String read(@NotNull ConfigNode root, @NotNull String path) throws ConfigException {
        String[] parts = path.split("\\.");
        ConfigNode node = root;
        for (int index = 0; index < parts.length - 1; index++) {
            node = node.section(parts[index]);
        }
        return node.optionalLines(parts[parts.length - 1]);
    }

    private static void warnUnknownKeys(@NotNull ConfigNode node, @NotNull String path,
            @NotNull Map<String, List<String>> childrenByParent) throws ConfigException {
        List<String> children = childrenByParent.get(path);
        if (children == null) {
            return;
        }

        node.warnUnknownKeys(children.toArray(new String[0]));
        for (String child : children) {
            String childPath = path.isEmpty() ? child : path + '.' + child;
            if (childrenByParent.containsKey(childPath)) {
                warnUnknownKeys(node.section(child), childPath, childrenByParent);
            }
        }
    }

    private static @NotNull Map<String, List<String>> childrenByParent() {
        Map<String, List<String>> children = new LinkedHashMap<>();
        for (MessageKey key : MessageKey.values()) {
            String[] parts = key.path().split("\\.");
            String parent = "";
            for (String part : parts) {
                List<String> siblings = children.get(parent);
                if (siblings == null) {
                    siblings = new ArrayList<>();
                    children.put(parent, siblings);
                }
                if (!siblings.contains(part)) {
                    siblings.add(part);
                }
                parent = parent.isEmpty() ? part : parent + '.' + part;
            }
        }
        return children;
    }
}
