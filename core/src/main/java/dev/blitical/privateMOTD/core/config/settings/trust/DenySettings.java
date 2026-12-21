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

package dev.blitical.privateMOTD.core.config.settings.trust;

import dev.blitical.privateMOTD.core.config.ConfigException;
import dev.blitical.privateMOTD.core.config.ConfigNode;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * The {@code trust.deny} section: rules that make a ping untrusted whatever the trust rules say.
 */
public final class DenySettings {

    private final boolean bannedPlayers;
    private final boolean bannedAddresses;
    private final boolean manual;
    private final @NotNull List<AddressRange> addresses;

    public DenySettings(boolean bannedPlayers, boolean bannedAddresses, boolean manual,
            @NotNull List<AddressRange> addresses) {
        this.bannedPlayers = bannedPlayers;
        this.bannedAddresses = bannedAddresses;
        this.manual = manual;
        this.addresses = Collections.unmodifiableList(new ArrayList<>(Objects.requireNonNull(addresses, "addresses")));
    }

    static @NotNull DenySettings read(@NotNull ConfigNode node) throws ConfigException {
        node.warnUnknownKeys("banned_players", "banned_addresses", "manual", "addresses");
        return new DenySettings(node.bool("banned_players", false), node.bool("banned_addresses", true),
                node.bool("manual", true), AddressRange.readAll(node, "addresses"));
    }

    public boolean bannedPlayers() {
        return bannedPlayers;
    }

    /**
     * @return whether IP-banned addresses ({@code /ban-ip}) are denied
     */
    public boolean bannedAddresses() {
        return bannedAddresses;
    }

    /**
     * @return whether players denied with {@code /privatemotd deny <player>} are denied
     */
    public boolean manual() {
        return manual;
    }

    public @NotNull List<AddressRange> addresses() {
        return addresses;
    }
}
