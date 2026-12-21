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

import dev.blitical.privateMOTD.core.address.KnownAddress;
import dev.blitical.privateMOTD.core.address.KnownAddressRegistry;
import dev.blitical.privateMOTD.core.address.KnownAddressRepository;
import dev.blitical.privateMOTD.core.config.ConfigFileReader;
import dev.blitical.privateMOTD.core.config.ConfigurationLoader;
import dev.blitical.privateMOTD.core.config.ConfigurationManager;
import dev.blitical.privateMOTD.core.config.settings.trust.AddressRange;
import dev.blitical.privateMOTD.core.player.PlayerChange;
import dev.blitical.privateMOTD.core.player.PlayerDirectory;
import dev.blitical.privateMOTD.core.player.PlayerRecord;
import dev.blitical.privateMOTD.core.player.PlayerRepository;
import dev.blitical.privateMOTD.core.trust.AccessLists;
import dev.blitical.privateMOTD.core.trust.ServerAccess;
import dev.blitical.privateMOTD.core.trust.TrustEvaluator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.yaml.snakeyaml.Yaml;

import java.net.InetAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Who reaches a whitelisted server is the plugin's security boundary, so every route in is pinned down here.
 */
class LoginFilterTest {

    private static final InetAddress STRANGER = AddressRange.parseLiteral("10.0.0.9");
    private static final InetAddress LOCALHOST = AddressRange.parseLiteral("127.0.0.1");
    private static final UUID WHITELISTED = UUID.randomUUID();
    private static final ConfigFileReader YAML = (content, sourceName) -> {
        Map<String, Object> document = new Yaml().load(content);
        return document;
    };

    private final ServerAccess serverAccess = new ServerAccess();
    private final FakeLookup lookup = new FakeLookup();
    private PlayerDirectory players;
    private LoginFilter filter;

    @Test
    void onlyFiltersWhileTheWhitelistIsOn(@TempDir Path folder) {
        setUp(folder, false, true);
        assertEquals(LoginVerdict.ALLOW, filter.decide(login(STRANGER, "Stranger", null)));
    }

    @Test
    void admitsTrustedAddressesAndWhitelistedPlayers(@TempDir Path folder) {
        setUp(folder, true, true);

        assertEquals(LoginVerdict.ALLOW, filter.decide(login(LOCALHOST, "Stranger", null)));
        assertEquals(LoginVerdict.ALLOW, filter.decide(login(STRANGER, "Anyone", WHITELISTED)));
        assertEquals(LoginVerdict.ALLOW, filter.decide(login(STRANGER, "OldName", null)));
        assertEquals(LoginVerdict.IGNORE, filter.decide(login(STRANGER, "Stranger", UUID.randomUUID())));
    }

    @Test
    void recognizesRenamedPlayersByTheirLastJoin(@TempDir Path folder) {
        setUp(folder, true, true);
        assertEquals(LoginVerdict.IGNORE, filter.decide(login(STRANGER, "NewName", null)));

        players.recordJoin(WHITELISTED, "NewName", 1, false);
        assertEquals(LoginVerdict.ALLOW, filter.decide(login(STRANGER, "NewName", null)));
    }

    @Test
    void looksUpUnknownNamesOnlyWhenEnabled(@TempDir Path folder) {
        setUp(folder, true, true);
        lookup.enabled = true;

        assertEquals(LoginVerdict.LOOKUP, filter.decide(login(STRANGER, "NewName", null)));
        assertEquals(LoginVerdict.IGNORE, filter.decide(login(STRANGER, "not a name!", null)));
        assertEquals(LoginVerdict.ALLOW, filter.decideAfterLookup(WHITELISTED));
        assertEquals(LoginVerdict.IGNORE, filter.decideAfterLookup(null));
    }

    @Test
    void offlineServersGoByTheNameNotTheClaimedId(@TempDir Path folder) {
        setUp(folder, true, false);
        lookup.enabled = true;
        UUID offlineId = UUID.nameUUIDFromBytes("OfflinePlayer:Offline".getBytes(StandardCharsets.UTF_8));
        serverAccess.update(access(true, false, offlineId, "Offline"));

        assertEquals(LoginVerdict.ALLOW, filter.decide(login(STRANGER, "Offline", UUID.randomUUID())));
        assertEquals(LoginVerdict.IGNORE, filter.decide(login(STRANGER, "Stranger", offlineId)));
    }

    @Test
    void deniedPlayersStayOutEvenWhenWhitelisted(@TempDir Path folder) {
        setUp(folder, true, true);
        players.recordJoin(WHITELISTED, "OldName", 1, false);
        players.setManuallyDenied(WHITELISTED, true);

        assertEquals(LoginVerdict.IGNORE, filter.decide(login(STRANGER, "OldName", WHITELISTED)));
    }

    private void setUp(Path folder, boolean whitelist, boolean onlineMode) {
        Logger logger = Logger.getAnonymousLogger();
        ConfigurationManager configuration = new ConfigurationManager(
                new ConfigurationLoader(folder, YAML, logger), logger);
        configuration.load(null);

        players = new PlayerDirectory(new NoPlayers(), Runnable::run, logger);
        KnownAddressRegistry addresses = new KnownAddressRegistry(new NoAddresses(), Runnable::run, logger);
        serverAccess.update(access(whitelist, onlineMode, WHITELISTED, "OldName"));
        TrustEvaluator trust = new TrustEvaluator(configuration, players, addresses, serverAccess, () -> 1L);
        filter = new LoginFilter(configuration, trust, serverAccess, players, lookup);
    }

    private static AccessLists access(boolean whitelist, boolean onlineMode, UUID whitelisted, String name) {
        return new AccessLists(whitelist, onlineMode, Collections.singletonMap(whitelisted, name),
                Collections.<UUID>emptySet(), Collections.<UUID>emptySet(), Collections.<String>emptySet());
    }

    private static LoginRequest login(InetAddress address, String name, UUID playerId) {
        return new LoginRequest(address, null, name, playerId);
    }

    private static final class FakeLookup implements UsernameLookup {

        private boolean enabled;

        @Override
        public boolean enabled() {
            return enabled;
        }

        @Override
        public CompletableFuture<UUID> lookup(String name) {
            return CompletableFuture.completedFuture(null);
        }
    }

    private static final class NoPlayers implements PlayerRepository {

        @Override
        public void initialize() {
        }

        @Override
        public Collection<PlayerRecord> loadAll() {
            return Collections.emptyList();
        }

        @Override
        public Collection<PlayerRecord> loadChanged() {
            return Collections.emptyList();
        }

        @Override
        public void save(Collection<PlayerChange> changes) {
        }
    }

    private static final class NoAddresses implements KnownAddressRepository {

        @Override
        public void initialize() {
        }

        @Override
        public Collection<KnownAddress> loadAll() {
            return Collections.emptyList();
        }

        @Override
        public Collection<KnownAddress> loadChanged() {
            return Collections.emptyList();
        }

        @Override
        public void save(Collection<KnownAddress> knownAddresses) {
        }

        @Override
        public void deleteOlderThan(long cutoffMillis) {
        }

        @Override
        public void deleteByPlayer(UUID playerId) {
        }
    }
}
