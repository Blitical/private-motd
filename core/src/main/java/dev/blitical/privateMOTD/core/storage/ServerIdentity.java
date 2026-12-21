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

package dev.blitical.privateMOTD.core.storage;

import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

/**
 * Tells servers without a configured name apart in a shared database, by a random name kept in the data folder.
 */
public final class ServerIdentity {

    private static final String FILE = "server-id.txt";

    private ServerIdentity() {
    }

    public static @NotNull String loadOrCreate(@NotNull Path dataFolder) throws StorageException {
        Path file = Objects.requireNonNull(dataFolder, "dataFolder").resolve(FILE);
        try {
            if (Files.isRegularFile(file)) {
                List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
                if (!lines.isEmpty()) {
                    return UUID.fromString(lines.get(0).trim()).toString();
                }
            }

            String id = UUID.randomUUID().toString();
            Files.write(file, Collections.singletonList(id), StandardCharsets.UTF_8);
            return id;
        } catch (IOException | IllegalArgumentException exception) {
            throw new StorageException("Could not read or create " + file, exception);
        }
    }
}
