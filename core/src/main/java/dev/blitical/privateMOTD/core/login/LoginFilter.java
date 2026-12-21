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

package dev.blitical.privateMOTD.core.login;

import dev.blitical.privateMOTD.core.config.ConfigurationManager;
import dev.blitical.privateMOTD.core.config.settings.UntrustedLoginPolicy;
import dev.blitical.privateMOTD.core.player.PlayerDirectory;
import dev.blitical.privateMOTD.core.player.PlayerRecord;
import dev.blitical.privateMOTD.core.trust.AccessLists;
import dev.blitical.privateMOTD.core.trust.PlayerTrust;
import dev.blitical.privateMOTD.core.trust.ServerAccess;
import dev.blitical.privateMOTD.core.trust.TrustDecision;
import dev.blitical.privateMOTD.core.trust.TrustReason;
import dev.blitical.privateMOTD.core.trust.TrustEvaluator;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.nio.charset.StandardCharsets;
import java.util.Objects;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * Decides which logins reach a whitelisted server. A stranger who is not whitelisted would otherwise be kicked
 * with "You are not whitelisted", which proves the server exists. Safe to call from any thread.
 */
public final class LoginFilter {

    private static final Pattern VALID_NAME = Pattern.compile("[A-Za-z0-9_]{1,16}");

    private final @NotNull ConfigurationManager configuration;
    private final @NotNull TrustEvaluator trust;
    private final @NotNull ServerAccess serverAccess;
    private final @NotNull PlayerDirectory players;
    private final @NotNull UsernameLookup usernameLookup;

    public LoginFilter(@NotNull ConfigurationManager configuration, @NotNull TrustEvaluator trust,
            @NotNull ServerAccess serverAccess, @NotNull PlayerDirectory players,
            @NotNull UsernameLookup usernameLookup) {
        this.configuration = Objects.requireNonNull(configuration, "configuration");
        this.trust = Objects.requireNonNull(trust, "trust");
        this.serverAccess = Objects.requireNonNull(serverAccess, "serverAccess");
        this.players = Objects.requireNonNull(players, "players");
        this.usernameLookup = Objects.requireNonNull(usernameLookup, "usernameLookup");
    }

    /**
     * @return whether any login can be ignored right now; when not, logins need not even be read
     */
    public boolean active() {
        return configuration.settings().network().untrustedLogins() == UntrustedLoginPolicy.IGNORE
                && serverAccess.current().whitelistEnforced();
    }

    public @NotNull LoginVerdict decide(@NotNull LoginRequest request) {
        if (!active()) {
            return LoginVerdict.ALLOW;
        }

        TrustDecision address = trust.evaluate(request.address(), request.hostname());
        if (address.trusted()) {
            return LoginVerdict.ALLOW;
        }
        if (address.reason() == TrustReason.DENIED_ADDRESS || address.reason() == TrustReason.BANNED_ADDRESS) {
            return LoginVerdict.IGNORE;
        }

        AccessLists access = serverAccess.current();
        UUID playerId = knownPlayerId(request, access);
        if (playerId != null) {
            return verdictFor(playerId, access);
        }
        boolean canLookUp = access.onlineMode() && usernameLookup.enabled()
                && VALID_NAME.matcher(request.name()).matches();
        return canLookUp ? LoginVerdict.LOOKUP : LoginVerdict.IGNORE;
    }

    /**
     * @param resolvedId the UUID the username lookup found, or {@code null} when it found none
     */
    public @NotNull LoginVerdict decideAfterLookup(@Nullable UUID resolvedId) {
        return resolvedId == null ? LoginVerdict.IGNORE : verdictFor(resolvedId, serverAccess.current());
    }

    public @NotNull UsernameLookup usernameLookup() {
        return usernameLookup;
    }

    private @NotNull LoginVerdict verdictFor(@NotNull UUID playerId, @NotNull AccessLists access) {
        PlayerTrust player = trust.evaluatePlayer(playerId);
        if (player.reason().denied()) {
            return LoginVerdict.IGNORE;
        }
        boolean admitted = access.isWhitelisted(playerId) || access.isOperator(playerId) || player.trusted();
        return admitted ? LoginVerdict.ALLOW : LoginVerdict.IGNORE;
    }

    private @Nullable UUID knownPlayerId(@NotNull LoginRequest request, @NotNull AccessLists access) {
        if (!access.onlineMode()) {
            return offlinePlayerId(request.name());
        }
        UUID claimedId = request.playerId();
        if (claimedId != null) {
            return claimedId;
        }

        UUID whitelistedId = access.whitelistedByName(request.name());
        if (whitelistedId != null) {
            return whitelistedId;
        }
        PlayerRecord record = players.findByName(request.name());
        return record == null ? null : record.id();
    }

    private static @NotNull UUID offlinePlayerId(@NotNull String name) {
        return UUID.nameUUIDFromBytes(("OfflinePlayer:" + name).getBytes(StandardCharsets.UTF_8));
    }
}
