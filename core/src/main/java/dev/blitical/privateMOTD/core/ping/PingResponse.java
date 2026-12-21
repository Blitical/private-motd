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

import dev.blitical.privateMOTD.core.trust.TrustDecision;
import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * How to answer a ping. Every {@code null} part means "send what the server would have sent".
 */
public final class PingResponse {

    private final @NotNull TrustDecision decision;
    private final boolean ignored;
    private final @Nullable Component motd;
    private final boolean playersHidden;
    private final @Nullable List<Component> hover;
    private final @Nullable Component version;

    private PingResponse(@NotNull TrustDecision decision, boolean ignored, @Nullable Component motd,
            boolean playersHidden, @Nullable List<Component> hover, @Nullable Component version) {
        this.decision = Objects.requireNonNull(decision, "decision");
        this.ignored = ignored;
        this.motd = motd;
        this.playersHidden = playersHidden;
        this.hover = hover == null ? null : Collections.unmodifiableList(new ArrayList<>(hover));
        this.version = version;
    }

    static @NotNull PingResponse ignore(@NotNull TrustDecision decision) {
        return new PingResponse(decision, true, null, false, null, null);
    }

    static @NotNull PingResponse answer(@NotNull TrustDecision decision, @Nullable Component motd,
            boolean playersHidden, @Nullable List<Component> hover, @Nullable Component version) {
        return new PingResponse(decision, false, motd, playersHidden, hover, version);
    }

    public @NotNull TrustDecision decision() {
        return decision;
    }

    /**
     * @return whether to send nothing at all, so the server looks switched off
     */
    public boolean ignored() {
        return ignored;
    }

    public @Nullable Component motd() {
        return motd;
    }

    /**
     * @return whether to show "???" instead of the player count
     */
    public boolean playersHidden() {
        return playersHidden;
    }

    /**
     * @return the lines shown when hovering over the player count, possibly none, or {@code null} for the real
     *         players
     */
    public @Nullable List<Component> hover() {
        return hover;
    }

    /**
     * @return whether anything besides the MOTD differs from what the server would have sent
     */
    public boolean changesMoreThanMotd() {
        return playersHidden || hover != null || version != null;
    }

    /**
     * @return the text shown in place of the player count, or {@code null} for the server's version
     */
    public @Nullable Component version() {
        return version;
    }
}
