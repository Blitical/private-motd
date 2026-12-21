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

package dev.blitical.privateMOTD.core.login.lookup;

import dev.blitical.privateMOTD.core.config.ConfigurationManager;
import dev.blitical.privateMOTD.core.config.settings.UsernameLookupSettings;
import dev.blitical.privateMOTD.core.login.UsernameLookup;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.function.LongSupplier;
import java.util.logging.Level;
import java.util.logging.Logger;
import java.util.regex.Pattern;

/**
 * Looks usernames up with Mojang, or with playerdb.co when Mojang gives no answer, at most {@code max_per_minute}
 * times a minute so scanners trying random names cannot use up the rate limits. Results, including Mojang's "no such
 * player", are cached for {@code cache_minutes}.
 */
public final class OnlineUsernameLookup implements UsernameLookup, AutoCloseable {

    private static final int WORKERS = 2;
    private static final int MAX_QUEUED = 32;
    private static final long IDLE_WORKER_SECONDS = 30;
    private static final Pattern VALID_NAME = Pattern.compile("[A-Za-z0-9_]{1,16}");

    private final @NotNull ConfigurationManager configuration;
    private final @NotNull String userAgent;
    private final @NotNull Logger logger;
    private final @NotNull LongSupplier clock;
    private final @NotNull ThreadPoolExecutor workers;
    private final @NotNull LookupCache cache = new LookupCache();
    private final @NotNull ConcurrentMap<String, CompletableFuture<UUID>> inFlight = new ConcurrentHashMap<>();
    private long windowStartMillis;
    private int lookupsInWindow;

    public OnlineUsernameLookup(@NotNull ConfigurationManager configuration, @NotNull String pluginVersion,
            @NotNull Logger logger, @NotNull LongSupplier clock) {
        this.configuration = Objects.requireNonNull(configuration, "configuration");
        this.userAgent = "PrivateMOTD/" + Objects.requireNonNull(pluginVersion, "pluginVersion");
        this.logger = Objects.requireNonNull(logger, "logger");
        this.clock = Objects.requireNonNull(clock, "clock");
        this.workers = new ThreadPoolExecutor(WORKERS, WORKERS, IDLE_WORKER_SECONDS, TimeUnit.SECONDS,
                new LinkedBlockingQueue<>(MAX_QUEUED), task -> {
                    Thread thread = new Thread(task, "PrivateMOTD Username Lookup");
                    thread.setDaemon(true);
                    return thread;
                });
        workers.allowCoreThreadTimeOut(true);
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
        LookupCache.Entry cached = cache.get(key, now);
        if (cached != null) {
            return CompletableFuture.completedFuture(cached.playerId());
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
        long deadlineNanos = System.nanoTime() + TimeUnit.SECONDS.toNanos(DEADLINE_SECONDS);
        try {
            workers.execute(() -> complete(key, created, deadlineNanos));
        } catch (RuntimeException exception) {
            // The queue is full, or the plugin is stopping.
            inFlight.remove(key, created);
            created.complete(null);
        }
        return created;
    }

    @Override
    public void close() {
        workers.shutdownNow();
        inFlight.values().forEach(pending -> pending.complete(null));
    }

    private void complete(@NotNull String key, @NotNull CompletableFuture<UUID> future, long deadlineNanos) {
        UUID playerId = null;
        try {
            playerId = find(key, deadlineNanos);
        } catch (IOException | RuntimeException exception) {
            logger.log(Level.FINE, "Could not look up " + key, exception);
        } finally {
            inFlight.remove(key, future);
            future.complete(playerId);
        }
    }

    private @Nullable UUID find(@NotNull String key, long deadlineNanos) throws IOException {
        if (expired(deadlineNanos)) {
            return null;
        }
        try {
            UUID playerId = ProfileApi.MOJANG.find(key, userAgent, deadlineNanos);
            remember(key, playerId);
            return playerId;
        } catch (IOException exception) {
            logger.log(Level.FINE, "Mojang could not look up " + key, exception);
        }

        if (expired(deadlineNanos)) {
            return null;
        }
        UUID playerId = ProfileApi.PLAYER_DB.find(key, userAgent, deadlineNanos);
        // It also misses accounts when Mojang is down, so only what it does find is worth keeping.
        if (playerId != null) {
            remember(key, playerId);
        }
        return playerId;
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
        cache.put(key, playerId, now, now + TimeUnit.MINUTES.toMillis(settings().cacheMinutes()));
    }

    private @NotNull UsernameLookupSettings settings() {
        return configuration.settings().network().usernameLookup();
    }

    private static boolean expired(long deadlineNanos) {
        return System.nanoTime() - deadlineNanos >= 0;
    }
}
