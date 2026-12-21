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
import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Who counts as trusted: the {@code trust} section of config.yml. A ping is trusted when its address or hostname is
 * trusted, or it belongs to a trusted player, and no deny rule applies.
 */
public final class TrustSettings {

    private static final Pattern HOSTNAME =
            Pattern.compile("[a-z0-9]([a-z0-9-]*[a-z0-9])?(\\.[a-z0-9]([a-z0-9-]*[a-z0-9])?)*");

    private final @NotNull PlayerTrustSettings players;
    private final @NotNull List<AddressRange> addresses;
    private final @NotNull List<String> hostnames;
    private final @NotNull DenySettings deny;
    private final @NotNull PlayerAddressPolicy playerAddresses;
    private final int forgetAfterDays;
    private final @NotNull SharedAddressPolicy sharedAddresses;

    public TrustSettings(@NotNull PlayerTrustSettings players, @NotNull List<AddressRange> addresses,
            @NotNull List<String> hostnames, @NotNull DenySettings deny, @NotNull PlayerAddressPolicy playerAddresses,
            int forgetAfterDays, @NotNull SharedAddressPolicy sharedAddresses) {
        if (forgetAfterDays < 0) {
            throw new IllegalArgumentException("forgetAfterDays must not be negative");
        }

        this.players = Objects.requireNonNull(players, "players");
        this.addresses = Collections.unmodifiableList(new ArrayList<>(Objects.requireNonNull(addresses, "addresses")));
        this.hostnames = Collections.unmodifiableList(new ArrayList<>(Objects.requireNonNull(hostnames, "hostnames")));
        this.deny = Objects.requireNonNull(deny, "deny");
        this.playerAddresses = Objects.requireNonNull(playerAddresses, "playerAddresses");
        this.forgetAfterDays = forgetAfterDays;
        this.sharedAddresses = Objects.requireNonNull(sharedAddresses, "sharedAddresses");
    }

    public static @NotNull TrustSettings read(@NotNull ConfigNode node) throws ConfigException {
        node.warnUnknownKeys("players", "addresses", "hostnames", "deny", "player_addresses", "forget_after_days",
                "shared_addresses");

        return new TrustSettings(PlayerTrustSettings.read(node.section("players")),
                AddressRange.readAll(node, "addresses"), readHostnames(node), DenySettings.read(node.section("deny")),
                node.enumValue("player_addresses", PlayerAddressPolicy.class, PlayerAddressPolicy.LATEST),
                node.integer("forget_after_days", 30, 0, Integer.MAX_VALUE),
                node.enumValue("shared_addresses", SharedAddressPolicy.class, SharedAddressPolicy.ANY));
    }

    public @NotNull PlayerTrustSettings players() {
        return players;
    }

    public @NotNull List<AddressRange> addresses() {
        return addresses;
    }

    /**
     * @return lowercase hostnames without a trailing dot; pings that connect through one of them are trusted
     */
    public @NotNull List<String> hostnames() {
        return hostnames;
    }

    public @NotNull DenySettings deny() {
        return deny;
    }

    public @NotNull PlayerAddressPolicy playerAddresses() {
        return playerAddresses;
    }

    /**
     * @return the number of days after which unused addresses are forgotten, or 0 to keep them forever
     */
    public int forgetAfterDays() {
        return forgetAfterDays;
    }

    public @NotNull SharedAddressPolicy sharedAddresses() {
        return sharedAddresses;
    }

    private static @NotNull List<String> readHostnames(@NotNull ConfigNode node) throws ConfigException {
        List<String> rawHostnames = node.stringList("hostnames");
        List<String> hostnames = new ArrayList<>(rawHostnames.size());
        for (int index = 0; index < rawHostnames.size(); index++) {
            String hostname = rawHostnames.get(index).trim().toLowerCase(Locale.ROOT);
            if (hostname.endsWith(".")) {
                hostname = hostname.substring(0, hostname.length() - 1);
            }
            if (!HOSTNAME.matcher(hostname).matches()) {
                throw node.error("hostnames[" + index + ']', '"' + rawHostnames.get(index)
                        + "\" is not a hostname; leave out the port and any \"http://\"");
            }
            hostnames.add(hostname);
        }
        return hostnames;
    }
}
