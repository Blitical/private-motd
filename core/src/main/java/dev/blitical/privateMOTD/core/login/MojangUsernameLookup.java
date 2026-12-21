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
import dev.blitical.privateMOTD.core.config.settings.UsernameLookupSettings;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.function.LongSupplier;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Looks usernames up with Mojang, at most {@code max_per_minute} times a minute so scanners trying random names
 * cannot use up Mojang's rate limit. Results, including "no such player", are cached for {@code cache_minutes}.
 */
public final class MojangUsernameLookup implements UsernameLookup, AutoCloseable {

    private static final String ENDPOINT = "https://api.minecraftservices.com/minecraft/profile/lookup/name/";
    private static final int TIMEOUT_MILLIS = 5000;
    private static final int MAX_RESPONSE_BYTES = 8192;
    private static final int CACHE_CLEANUP_SIZE = 10_000;
    private static final Pattern ID = Pattern.compile("\"id\"\\s*:\\s*\"([0-9a-fA-F]{32})\"");
    private static final Pattern VALID_NAME = Pattern.compile("[A-Za-z0-9_]{1,16}");

    private final @NotNull ConfigurationManager configuration;
    private final @NotNull String userAgent;
    private final @NotNull Logger logger;
    private final @NotNull LongSupplier clock;
    private final @NotNull ExecutorService executor;
    private final @NotNull ConcurrentMap<String, CachedResult> cache = new ConcurrentHashMap<>();
    private final @NotNull ConcurrentMap<String, CompletableFuture<UUID>> inFlight = new ConcurrentHashMap<>();
    private long windowStartMillis;
    private int lookupsInWindow;

    public MojangUsernameLookup(@NotNull ConfigurationManager configuration, @NotNull String pluginVersion,
            @NotNull Logger logger, @NotNull LongSupplier clock) {
        this.configuration = Objects.requireNonNull(configuration, "configuration");
        this.userAgent = "PrivateMOTD/" + Objects.requireNonNull(pluginVersion, "pluginVersion");
        this.logger = Objects.requireNonNull(logger, "logger");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.executor = Executors.newSingleThreadExecutor(task -> {
            Thread thread = new Thread(task, "PrivateMOTD Username Lookup");
            thread.setDaemon(true);
            return thread;
        });
    }

    @Override
    public boolean enabled() {
        return settings().enabled();
    }

    @Override
    public @NotNull CompletableFuture<UUID> lookup(@NotNull String name) {
        if (!VALID_NAME.matcher(name).matches()) {
            return CompletableFuture.completedFuture(null);
        }
        String key = name.toLowerCase(Locale.ROOT);
        long now = clock.getAsLong();
        CachedResult cached = cache.get(key);
        if (cached != null && cached.expiresAtMillis > now) {
            return CompletableFuture.completedFuture(cached.playerId);
        }

        CompletableFuture<UUID> pending = inFlight.get(key);
        if (pending != null) {
            return pending;
        }
        if (!takeAllowance(now)) {
            return CompletableFuture.completedFuture(null);
        }

        CompletableFuture<UUID> created = new CompletableFuture<>();
        CompletableFuture<UUID> existing = inFlight.putIfAbsent(key, created);
        if (existing != null) {
            return existing;
        }
        try {
            executor.execute(() -> complete(key, created));
        } catch (RuntimeException exception) {
            inFlight.remove(key, created);
            created.complete(null);
        }
        return created;
    }

    @Override
    public void close() {
        executor.shutdownNow();
    }

    private void complete(@NotNull String key, @NotNull CompletableFuture<UUID> future) {
        UUID playerId = null;
        try {
            Lookup result = request(key);
            if (result.answered) {
                playerId = result.playerId;
                remember(key, playerId);
            }
        } catch (IOException | RuntimeException exception) {
            logger.log(Level.FINE, "Could not look up " + key, exception);
        } finally {
            inFlight.remove(key, future);
            future.complete(playerId);
        }
    }

    private @NotNull Lookup request(@NotNull String name) throws IOException {
        HttpURLConnection connection = (HttpURLConnection) new URL(ENDPOINT + name).openConnection();
        try {
            connection.setConnectTimeout(TIMEOUT_MILLIS);
            connection.setReadTimeout(TIMEOUT_MILLIS);
            connection.setRequestProperty("User-Agent", userAgent);
            connection.setRequestProperty("Accept", "application/json");

            int status = connection.getResponseCode();
            if (status == HttpURLConnection.HTTP_NOT_FOUND) {
                return Lookup.NO_SUCH_PLAYER;
            }
            if (status != HttpURLConnection.HTTP_OK) {
                return Lookup.FAILED;
            }

            Matcher id = ID.matcher(read(connection.getInputStream()));
            return id.find() ? Lookup.found(parseUndashed(id.group(1))) : Lookup.FAILED;
        } finally {
            connection.disconnect();
        }
    }

    private synchronized boolean takeAllowance(long now) {
        if (now - windowStartMillis >= TimeUnit.MINUTES.toMillis(1)) {
            windowStartMillis = now;
            lookupsInWindow = 0;
        }
        if (lookupsInWindow >= settings().maxPerMinute()) {
            return false;
        }
        lookupsInWindow++;
        return true;
    }

    private void remember(@NotNull String key, @Nullable UUID playerId) {
        long now = clock.getAsLong();
        if (cache.size() >= CACHE_CLEANUP_SIZE) {
            cache.values().removeIf(result -> result.expiresAtMillis <= now);
        }
        cache.put(key, new CachedResult(playerId, now + TimeUnit.MINUTES.toMillis(settings().cacheMinutes())));
    }

    private @NotNull UsernameLookupSettings settings() {
        return configuration.settings().network().usernameLookup();
    }

    private static @NotNull String read(@NotNull InputStream input) throws IOException {
        try (InputStream stream = input) {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            byte[] chunk = new byte[1024];
            int read;
            while ((read = stream.read(chunk)) != -1 && bytes.size() < MAX_RESPONSE_BYTES) {
                bytes.write(chunk, 0, read);
            }
            return new String(bytes.toByteArray(), StandardCharsets.UTF_8);
        }
    }

    private static @NotNull UUID parseUndashed(@NotNull String hex) {
        return new UUID(Long.parseUnsignedLong(hex.substring(0, 16), 16),
                Long.parseUnsignedLong(hex.substring(16), 16));
    }

    private static final class CachedResult {

        private final @Nullable UUID playerId;
        private final long expiresAtMillis;

        private CachedResult(@Nullable UUID playerId, long expiresAtMillis) {
            this.playerId = playerId;
            this.expiresAtMillis = expiresAtMillis;
        }
    }

    private static final class Lookup {

        private static final Lookup NO_SUCH_PLAYER = new Lookup(true, null);
        private static final Lookup FAILED = new Lookup(false, null);

        private final boolean answered;
        private final @Nullable UUID playerId;

        private Lookup(boolean answered, @Nullable UUID playerId) {
            this.answered = answered;
            this.playerId = playerId;
        }

        private static @NotNull Lookup found(@NotNull UUID playerId) {
            return new Lookup(true, playerId);
        }
    }
}
