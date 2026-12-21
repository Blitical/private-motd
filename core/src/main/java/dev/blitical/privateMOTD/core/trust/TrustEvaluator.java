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

package dev.blitical.privateMOTD.core.trust;

import dev.blitical.privateMOTD.core.address.KnownAddress;
import dev.blitical.privateMOTD.core.address.KnownAddressRegistry;
import dev.blitical.privateMOTD.core.config.ConfigurationManager;
import dev.blitical.privateMOTD.core.config.settings.trust.AddressRange;
import dev.blitical.privateMOTD.core.config.settings.trust.DenySettings;
import dev.blitical.privateMOTD.core.config.settings.trust.PlayerAddressPolicy;
import dev.blitical.privateMOTD.core.config.settings.trust.PlayerTrustSettings;
import dev.blitical.privateMOTD.core.config.settings.trust.SharedAddressPolicy;
import dev.blitical.privateMOTD.core.config.settings.trust.TrustSettings;
import dev.blitical.privateMOTD.core.player.PlayerDirectory;
import dev.blitical.privateMOTD.core.player.PlayerRecord;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.net.InetAddress;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.function.LongSupplier;

/**
 * Decides whether a ping is trusted. Deny rules are checked first and always win, including a denied player at a
 * shared address; then trusted addresses and hostnames; then the players who joined from the address, combined by
 * {@code trust.shared_addresses}.
 * Safe to call from any thread: it only reads in-memory state.
 */
public final class TrustEvaluator {

    private final @NotNull ConfigurationManager configuration;
    private final @NotNull PlayerDirectory players;
    private final @NotNull KnownAddressRegistry addresses;
    private final @NotNull ServerAccess serverAccess;
    private final @NotNull LongSupplier clock;

    public TrustEvaluator(@NotNull ConfigurationManager configuration, @NotNull PlayerDirectory players,
            @NotNull KnownAddressRegistry addresses, @NotNull ServerAccess serverAccess, @NotNull LongSupplier clock) {
        this.configuration = Objects.requireNonNull(configuration, "configuration");
        this.players = Objects.requireNonNull(players, "players");
        this.addresses = Objects.requireNonNull(addresses, "addresses");
        this.serverAccess = Objects.requireNonNull(serverAccess, "serverAccess");
        this.clock = Objects.requireNonNull(clock, "clock");
    }

    /**
     * @param hostname the hostname the client connected through, lowercase without port, or {@code null} when
     *         unknown
     */
    public @NotNull TrustDecision evaluate(@NotNull InetAddress address, @Nullable String hostname) {
        TrustSettings trust = configuration.settings().trust();
        String key = KnownAddress.text(address);

        for (AddressRange range : trust.deny().addresses()) {
            if (range.contains(address)) {
                return TrustDecision.of(TrustReason.DENIED_ADDRESS, range.toString());
            }
        }
        if (trust.deny().bannedAddresses() && serverAccess.current().isAddressBanned(key)) {
            return TrustDecision.of(TrustReason.BANNED_ADDRESS, key);
        }
        for (AddressRange range : trust.addresses()) {
            if (range.contains(address)) {
                return TrustDecision.of(TrustReason.TRUSTED_ADDRESS, range.toString());
            }
        }
        if (hostname != null && trust.hostnames().contains(hostname)) {
            return TrustDecision.of(TrustReason.TRUSTED_HOSTNAME, hostname);
        }

        return evaluatePlayersAt(key, trust);
    }

    public @NotNull PlayerTrust evaluatePlayer(@NotNull UUID playerId) {
        PlayerRecord record = players.get(playerId);
        String name = record == null ? playerId.toString() : record.name();
        return new PlayerTrust(playerId, name, playerReason(playerId, record));
    }

    private @NotNull TrustDecision evaluatePlayersAt(@NotNull String address, @NotNull TrustSettings trust) {
        List<UUID> candidates = activePlayersAt(address, trust);
        if (candidates.isEmpty()) {
            return TrustDecision.of(TrustReason.UNKNOWN_ADDRESS, address);
        }

        SharedAddressPolicy shared = trust.sharedAddresses();
        if (shared == SharedAddressPolicy.NONE && candidates.size() > 1) {
            return TrustDecision.of(TrustReason.SHARED_ADDRESS, String.valueOf(candidates.size()));
        }

        PlayerTrust firstTrusted = null;
        PlayerTrust firstUntrusted = null;
        for (UUID candidate : candidates) {
            PlayerTrust playerTrust = evaluatePlayer(candidate);
            if (playerTrust.reason().denied()) {
                return TrustDecision.byPlayer(playerTrust);
            }
            if (playerTrust.trusted()) {
                firstTrusted = firstTrusted == null ? playerTrust : firstTrusted;
            } else {
                firstUntrusted = firstUntrusted == null ? playerTrust : firstUntrusted;
            }
        }

        PlayerTrust deciding = shared == SharedAddressPolicy.ALL
                ? (firstUntrusted == null ? firstTrusted : firstUntrusted)
                : (firstTrusted == null ? firstUntrusted : firstTrusted);
        return TrustDecision.byPlayer(Objects.requireNonNull(deciding, "deciding"));
    }

    private @NotNull List<UUID> activePlayersAt(@NotNull String address, @NotNull TrustSettings trust) {
        Map<UUID, Long> sightings = addresses.playersAt(address);
        if (sightings.isEmpty()) {
            return new ArrayList<>(0);
        }

        int forgetAfterDays = trust.forgetAfterDays();
        long cutoff = forgetAfterDays == 0
                ? Long.MIN_VALUE
                : clock.getAsLong() - TimeUnit.DAYS.toMillis(forgetAfterDays);
        boolean latestOnly = trust.playerAddresses() == PlayerAddressPolicy.LATEST;

        List<UUID> candidates = new ArrayList<>(sightings.size());
        for (Map.Entry<UUID, Long> sighting : sightings.entrySet()) {
            if (sighting.getValue() < cutoff) {
                continue;
            }
            if (latestOnly && !address.equals(addresses.latestAddress(sighting.getKey()))) {
                continue;
            }
            candidates.add(sighting.getKey());
        }
        return candidates;
    }

    private @NotNull PlayerTrustReason playerReason(@NotNull UUID playerId, @Nullable PlayerRecord record) {
        TrustSettings trust = configuration.settings().trust();
        DenySettings deny = trust.deny();
        PlayerTrustSettings rules = trust.players();
        AccessLists access = serverAccess.current();

        if (deny.bannedPlayers() && access.isBanned(playerId)) {
            return PlayerTrustReason.DENIED_BANNED;
        }
        if (deny.manual() && record != null && record.manuallyDenied()) {
            return PlayerTrustReason.DENIED_MANUALLY;
        }
        if (rules.whitelist() && access.isWhitelisted(playerId)) {
            return PlayerTrustReason.WHITELISTED;
        }
        if (rules.operators() && access.isOperator(playerId)) {
            return PlayerTrustReason.OPERATOR;
        }
        if (record == null) {
            return PlayerTrustReason.NO_RULE;
        }
        if (rules.permission() && record.permissionTrusted()) {
            return PlayerTrustReason.PERMISSION;
        }
        if (rules.manual() && record.manuallyTrusted()) {
            return PlayerTrustReason.MANUALLY_TRUSTED;
        }
        if (rules.joined()) {
            long requiredSeconds = TimeUnit.MINUTES.toSeconds(rules.minPlaytimeMinutes());
            return record.playtimeSeconds() >= requiredSeconds
                    ? PlayerTrustReason.JOINED
                    : PlayerTrustReason.NOT_ENOUGH_PLAYTIME;
        }
        return PlayerTrustReason.NO_RULE;
    }
}
