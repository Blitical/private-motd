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

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * What one audience (trusted or untrusted) sees. Unset values inherit from the parent profile, and fall back to
 * what the server would normally send.
 */
public final class AudienceResponse {

    private final @Nullable PingMode ping;
    private final @Nullable List<MotdEntry> motd;
    private final @NotNull PlayerSettings players;
    private final @NotNull VersionSettings version;

    public AudienceResponse(@Nullable PingMode ping, @Nullable List<MotdEntry> motd, @NotNull PlayerSettings players,
            @NotNull VersionSettings version) {
        if (motd != null && motd.isEmpty()) {
            throw new IllegalArgumentException("motd must be null or contain at least one entry");
        }

        this.ping = ping;
        this.motd = motd == null ? null : Collections.unmodifiableList(new ArrayList<>(motd));
        this.players = Objects.requireNonNull(players, "players");
        this.version = Objects.requireNonNull(version, "version");
    }

    static @NotNull AudienceResponse read(@NotNull ConfigNode node) throws ConfigException {
        node.warnUnknownKeys("ping", "motd", "players", "version");
        return new AudienceResponse(node.optionalEnum("ping", PingMode.class), readMotd(node),
                PlayerSettings.read(node.section("players")), VersionSettings.read(node.section("version")));
    }

    @NotNull AudienceResponse inherit(@NotNull AudienceResponse parent) {
        return new AudienceResponse(ping != null ? ping : parent.ping, motd != null ? motd : parent.motd,
                players.inherit(parent.players), version.inherit(parent.version));
    }

    public @NotNull PingMode ping() {
        return ping == null ? PingMode.ANSWER : ping;
    }

    /**
     * @return the MOTD candidates, or {@code null} to send the server's own MOTD
     */
    public @Nullable List<MotdEntry> motd() {
        return motd;
    }

    public @NotNull PlayerSettings players() {
        return players;
    }

    public @NotNull VersionSettings version() {
        return version;
    }

    private static @Nullable List<MotdEntry> readMotd(@NotNull ConfigNode node) throws ConfigException {
        List<Object> rawEntries = node.optionalList("motd");
        if (rawEntries == null) {
            return null;
        }
        if (rawEntries.isEmpty()) {
            throw node.error("motd", "needs at least one entry; leave it out to send the server's own MOTD");
        }

        List<MotdEntry> entries = new ArrayList<>(rawEntries.size());
        for (int index = 0; index < rawEntries.size(); index++) {
            Object rawEntry = rawEntries.get(index);
            if (rawEntry == null) {
                throw node.error("motd[" + index + ']', "is empty");
            }
            entries.add(MotdEntry.read(node, "motd", index, rawEntry));
        }
        return entries;
    }
}
