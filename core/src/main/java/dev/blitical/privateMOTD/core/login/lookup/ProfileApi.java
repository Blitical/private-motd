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

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.SocketTimeoutException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A web service that finds the account behind a username.
 */
final class ProfileApi {

    static final ProfileApi MOJANG =
            new ProfileApi("https://api.minecraftservices.com/minecraft/profile/lookup/name/", "id");
    static final ProfileApi PLAYER_DB = new ProfileApi("https://playerdb.co/api/player/minecraft/", "raw_id");

    private static final int TIMEOUT_MILLIS = 2000;
    private static final int MAX_RESPONSE_BYTES = 16_384;

    private final @NotNull String endpoint;
    private final @NotNull Pattern idPattern;

    /**
     * @param endpoint what the username is appended to
     * @param idField the JSON field with the account's UUID without dashes
     */
    ProfileApi(@NotNull String endpoint, @NotNull String idField) {
        this.endpoint = Objects.requireNonNull(endpoint, "endpoint");
        Objects.requireNonNull(idField, "idField");
        this.idPattern = Pattern.compile('"' + idField + "\"\\s*:\\s*\"([0-9a-fA-F]{32})\"");
    }

    /**
     * @param name a valid username, as it becomes part of the address
     * @param deadlineNanos the {@link System#nanoTime()} after which a slow answer is given up on
     * @return the account's UUID, or {@code null} when there is no such account
     * @throws IOException when the service gave no usable answer
     */
    @Nullable UUID find(@NotNull String name, @NotNull String userAgent, long deadlineNanos) throws IOException {
        HttpURLConnection connection = (HttpURLConnection) new URL(endpoint + name).openConnection();
        try {
            connection.setConnectTimeout(TIMEOUT_MILLIS);
            connection.setReadTimeout(TIMEOUT_MILLIS);
            connection.setRequestProperty("User-Agent", userAgent);
            connection.setRequestProperty("Accept", "application/json");

            int status = connection.getResponseCode();
            if (status == HttpURLConnection.HTTP_NOT_FOUND) {
                return null;
            }
            if (status != HttpURLConnection.HTTP_OK) {
                throw new IOException(endpoint + " answered with status " + status);
            }

            Matcher id = idPattern.matcher(read(connection.getInputStream(), deadlineNanos));
            if (!id.find()) {
                throw new IOException(endpoint + " answered without a UUID");
            }
            return parseUndashed(id.group(1));
        } finally {
            connection.disconnect();
        }
    }

    private static @NotNull String read(@NotNull InputStream input, long deadlineNanos) throws IOException {
        try (InputStream stream = input) {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            byte[] chunk = new byte[1024];
            int read;
            while ((read = stream.read(chunk)) != -1 && bytes.size() < MAX_RESPONSE_BYTES) {
                if (System.nanoTime() - deadlineNanos >= 0) {
                    throw new SocketTimeoutException("The answer took too long");
                }
                bytes.write(chunk, 0, read);
            }
            return new String(bytes.toByteArray(), StandardCharsets.UTF_8);
        }
    }

    private static @NotNull UUID parseUndashed(@NotNull String hex) {
        return new UUID(Long.parseUnsignedLong(hex.substring(0, 16), 16),
                Long.parseUnsignedLong(hex.substring(16), 16));
    }
}
