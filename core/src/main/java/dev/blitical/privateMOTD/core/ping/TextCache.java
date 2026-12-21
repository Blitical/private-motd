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

import dev.blitical.privateMOTD.core.config.Configuration;
import dev.blitical.privateMOTD.core.text.TextRenderer;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.jetbrains.annotations.NotNull;

import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Parses profile text once per configuration instead of once per ping. Text with per-ping placeholders is parsed
 * every time.
 */
final class TextCache {

    private final @NotNull TextRenderer renderer;
    private final @NotNull AtomicReference<Generation> generation = new AtomicReference<>();

    TextCache(@NotNull TextRenderer renderer) {
        this.renderer = Objects.requireNonNull(renderer, "renderer");
    }

    @NotNull Component parse(@NotNull Configuration owner, @NotNull String text, @NotNull TagResolver placeholders) {
        if (PingPlaceholders.isUsedIn(text)) {
            return renderer.parse(text, placeholders);
        }

        Generation current = generation.get();
        if (current == null || current.owner != owner) {
            Generation fresh = new Generation(owner);
            current = generation.compareAndSet(current, fresh) ? fresh : generation.get();
        }
        return current.parsed.computeIfAbsent(text, renderer::parse);
    }

    private static final class Generation {

        private final @NotNull Configuration owner;
        private final @NotNull ConcurrentMap<String, Component> parsed = new ConcurrentHashMap<>();

        private Generation(@NotNull Configuration owner) {
            this.owner = owner;
        }
    }
}
