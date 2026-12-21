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
import dev.blitical.privateMOTD.core.address.KnownAddressRepository;
import dev.blitical.privateMOTD.core.config.ConfigFileReader;
import dev.blitical.privateMOTD.core.config.ConfigurationLoader;
import dev.blitical.privateMOTD.core.config.ConfigurationManager;
import dev.blitical.privateMOTD.core.config.settings.trust.AddressRange;
import dev.blitical.privateMOTD.core.player.PlayerChange;
import dev.blitical.privateMOTD.core.player.PlayerDirectory;
import dev.blitical.privateMOTD.core.player.PlayerRecord;
import dev.blitical.privateMOTD.core.player.PlayerRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.yaml.snakeyaml.Yaml;

import java.io.IOException;
import java.net.InetAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.logging.Logger;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * The rule order decides who sees the MOTD, so a reordering here would silently expose or hide servers.
 */
class TrustEvaluatorTest {

    private static final long NOW = TimeUnit.DAYS.toMillis(1000);
    private static final String SHARED = "10.0.0.1";
    private static final ConfigFileReader YAML = (content, sourceName) -> {
        Map<String, Object> document = new Yaml().load(content);
        return document;
    };

    private final UUID trusted = UUID.randomUUID();
    private final UUID untrusted = UUID.randomUUID();

    @Test
    void sharedAddressPolicyCombinesPlayers(@TempDir Path folder) throws IOException {
        assertEquals(TrustReason.TRUSTED_PLAYER, sharedAddress(folder.resolve("any"), "ANY").reason());
        assertEquals(TrustReason.UNTRUSTED_PLAYER, sharedAddress(folder.resolve("all"), "ALL").reason());
        assertEquals(TrustReason.SHARED_ADDRESS, sharedAddress(folder.resolve("none"), "NONE").reason());
    }

    @Test
    void deniedPlayerKeepsSharedAddressUntrusted(@TempDir Path folder) throws IOException {
        Fixture fixture = new Fixture(folder, "shared_addresses: ANY");
        fixture.join(trusted, SHARED, NOW);
        fixture.join(untrusted, SHARED, NOW);
        fixture.players.setManuallyTrusted(trusted, true);
        fixture.players.setManuallyDenied(untrusted, true);

        assertEquals(TrustReason.UNTRUSTED_PLAYER, fixture.evaluate(SHARED).reason());
        assertEquals(PlayerTrustReason.DENIED_MANUALLY, fixture.evaluate(SHARED).player().reason());
    }

    @Test
    void onlyRecentLatestAddressesCount(@TempDir Path folder) throws IOException {
        Fixture fixture = new Fixture(folder, "player_addresses: LATEST\n  forget_after_days: 30");
        fixture.join(trusted, "10.0.0.2", NOW - TimeUnit.DAYS.toMillis(2));
        fixture.join(trusted, "10.0.0.3", NOW - TimeUnit.DAYS.toMillis(1));
        fixture.join(untrusted, "10.0.0.4", NOW - TimeUnit.DAYS.toMillis(31));
        fixture.players.setManuallyTrusted(trusted, true);
        fixture.players.setManuallyTrusted(untrusted, true);

        assertEquals(TrustReason.UNKNOWN_ADDRESS, fixture.evaluate("10.0.0.2").reason());
        assertEquals(TrustReason.TRUSTED_PLAYER, fixture.evaluate("10.0.0.3").reason());
        assertEquals(TrustReason.UNKNOWN_ADDRESS, fixture.evaluate("10.0.0.4").reason());
    }

    @Test
    void denyRangesBeatTrustedRanges(@TempDir Path folder) throws IOException {
        Fixture fixture = new Fixture(folder, "addresses: [ \"10.0.0.0/8\" ]\n"
                + "  deny:\n    addresses: [ \"10.1.0.0/16\" ]");

        assertEquals(TrustReason.TRUSTED_ADDRESS, fixture.evaluate("10.2.0.1").reason());
        assertEquals(TrustReason.DENIED_ADDRESS, fixture.evaluate("10.1.0.1").reason());
    }

    @Test
    void joinedPlayersNeedTheMinimumPlaytime(@TempDir Path folder) throws IOException {
        Fixture fixture = new Fixture(folder, "players:\n    joined: true\n    min_playtime_minutes: 10");
        fixture.join(trusted, SHARED, NOW);

        fixture.players.addPlaytime(trusted, TimeUnit.MINUTES.toSeconds(10) - 1);
        assertEquals(PlayerTrustReason.NOT_ENOUGH_PLAYTIME, fixture.trust.evaluatePlayer(trusted).reason());
        fixture.players.addPlaytime(trusted, 1);
        assertEquals(PlayerTrustReason.JOINED, fixture.trust.evaluatePlayer(trusted).reason());
    }

    private TrustDecision sharedAddress(Path folder, String policy) throws IOException {
        Fixture fixture = new Fixture(folder, "shared_addresses: " + policy);
        fixture.join(trusted, SHARED, NOW);
        fixture.join(untrusted, SHARED, NOW);
        fixture.players.setManuallyTrusted(trusted, true);
        return fixture.evaluate(SHARED);
    }

    private static final class Fixture {

        private final PlayerDirectory players;
        private final KnownAddressRegistry addresses;
        private final TrustEvaluator trust;

        Fixture(Path folder, String trustSection) throws IOException {
            Files.createDirectories(folder);
            String config = "config_version: 1\ntrust:\n  addresses: [ ]\n  " + trustSection + '\n';
            Files.write(folder.resolve("config.yml"), config.getBytes(StandardCharsets.UTF_8));

            Logger logger = Logger.getAnonymousLogger();
            ConfigurationManager configuration = new ConfigurationManager(
                    new ConfigurationLoader(folder, YAML, logger), logger);
            configuration.load(null);

            players = new PlayerDirectory(new NoPlayers(), Runnable::run, logger);
            addresses = new KnownAddressRegistry(new NoAddresses(), Runnable::run, logger);
            trust = new TrustEvaluator(configuration, players, addresses, new ServerAccess(), () -> NOW);
        }

        void join(UUID player, String address, long atMillis) {
            players.recordJoin(player, player.toString().substring(0, 16), atMillis, false);
            addresses.remember(parse(address), player, atMillis);
        }

        TrustDecision evaluate(String address) {
            return trust.evaluate(parse(address), null);
        }

        private static InetAddress parse(String address) {
            return AddressRange.parseLiteral(address);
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
