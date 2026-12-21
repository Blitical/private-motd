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

package dev.blitical.privateMOTD.core.storage.file;

import dev.blitical.privateMOTD.core.storage.StorageException;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Predicate;
import java.util.logging.Logger;

/**
 * One table held in memory and saved as a tab-separated file. Changes apply to memory at once; {@link #flush}
 * rewrites the file through a temporary file, so a crash never leaves it half written.
 */
final class FileTable<V> {

    private static final char SEPARATOR = '\t';

    private final @NotNull Path file;
    private final @NotNull RowCodec<V> codec;
    private final @NotNull Logger logger;
    private final @NotNull ConcurrentMap<String, V> rows = new ConcurrentHashMap<>();
    private final @NotNull AtomicBoolean dirty = new AtomicBoolean();
    private volatile boolean loaded;

    FileTable(@NotNull Path file, @NotNull RowCodec<V> codec, @NotNull Logger logger) {
        this.file = Objects.requireNonNull(file, "file");
        this.codec = Objects.requireNonNull(codec, "codec");
        this.logger = Objects.requireNonNull(logger, "logger");
    }

    /**
     * Reads the file unless that already worked. Until it does the table refuses every use, so an unreadable file is
     * never replaced by an empty one.
     */
    private void load() throws StorageException {
        if (loaded) {
            return;
        }
        synchronized (this) {
            if (!loaded) {
                if (!Files.notExists(file)) {
                    rows.putAll(read());
                }
                loaded = true;
            }
        }
    }

    @NotNull Collection<V> values() throws StorageException {
        load();
        return rows.values();
    }

    @Nullable V get(@NotNull String key) throws StorageException {
        load();
        return rows.get(key);
    }

    void put(@NotNull V row) throws StorageException {
        load();
        rows.put(codec.key(row), row);
        dirty.set(true);
    }

    void removeIf(@NotNull Predicate<V> condition) throws StorageException {
        load();
        if (rows.values().removeIf(condition)) {
            dirty.set(true);
        }
    }

    synchronized void flush() throws StorageException {
        if (!dirty.getAndSet(false)) {
            return;
        }

        Path temporary = file.resolveSibling(file.getFileName() + ".tmp");
        try {
            Files.createDirectories(file.getParent());
            try (BufferedWriter writer = Files.newBufferedWriter(temporary, StandardCharsets.UTF_8)) {
                for (V row : rows.values()) {
                    writer.write(join(codec.encode(row)));
                    writer.newLine();
                }
            }
            move(temporary);
        } catch (IOException exception) {
            dirty.set(true);
            throw new StorageException("Could not write " + file, exception);
        }
    }

    private @NotNull Map<String, V> read() throws StorageException {
        Map<String, V> read = new HashMap<>();
        int skipped = 0;
        String firstProblem = null;
        // Unlike Files.newBufferedReader, this replaces damaged characters instead of giving up on the whole file.
        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(Files.newInputStream(file), StandardCharsets.UTF_8))) {
            String line;
            int lineNumber = 0;
            while ((line = reader.readLine()) != null) {
                lineNumber++;
                if (line.isEmpty()) {
                    continue;
                }
                try {
                    V row = codec.decode(split(line));
                    read.put(codec.key(row), row);
                } catch (IllegalArgumentException exception) {
                    if (skipped++ == 0) {
                        firstProblem = "line " + lineNumber + ": " + exception.getMessage();
                    }
                }
            }
            if (skipped > 0) {
                Path backup = file.resolveSibling(file.getFileName() + ".bak");
                Files.copy(file, backup, StandardCopyOption.REPLACE_EXISTING);
                logger.warning("Skipped " + skipped + " unreadable lines of " + file.getFileName()
                        + " and kept the original as " + backup.getFileName() + "; first " + firstProblem);
            }
            return read;
        } catch (IOException exception) {
            throw new StorageException("Could not read " + file, exception);
        }
    }

    private void move(@NotNull Path temporary) throws IOException {
        try {
            Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (AtomicMoveNotSupportedException exception) {
            Files.move(temporary, file, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private static @NotNull String join(@NotNull String[] fields) {
        StringBuilder line = new StringBuilder();
        for (int index = 0; index < fields.length; index++) {
            if (index > 0) {
                line.append(SEPARATOR);
            }
            escape(fields[index], line);
        }
        return line.toString();
    }

    private static void escape(@NotNull String field, @NotNull StringBuilder out) {
        for (int index = 0; index < field.length(); index++) {
            char character = field.charAt(index);
            switch (character) {
                case '\\':
                    out.append("\\\\");
                    break;
                case '\t':
                    out.append("\\t");
                    break;
                case '\n':
                    out.append("\\n");
                    break;
                case '\r':
                    out.append("\\r");
                    break;
                default:
                    out.append(character);
                    break;
            }
        }
    }

    private static @NotNull String[] split(@NotNull String line) {
        String[] fields = line.split(String.valueOf(SEPARATOR), -1);
        for (int index = 0; index < fields.length; index++) {
            fields[index] = unescape(fields[index]);
        }
        return fields;
    }

    private static @NotNull String unescape(@NotNull String field) {
        if (field.indexOf('\\') < 0) {
            return field;
        }
        StringBuilder out = new StringBuilder(field.length());
        for (int index = 0; index < field.length(); index++) {
            char character = field.charAt(index);
            if (character != '\\' || index + 1 == field.length()) {
                out.append(character);
                continue;
            }
            char escaped = field.charAt(++index);
            out.append(escaped == 't' ? '\t' : escaped == 'n' ? '\n' : escaped == 'r' ? '\r' : escaped);
        }
        return out.toString();
    }
}
