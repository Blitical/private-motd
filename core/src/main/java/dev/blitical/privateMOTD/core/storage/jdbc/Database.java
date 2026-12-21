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

package dev.blitical.privateMOTD.core.storage.jdbc;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.Objects;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Runs work on one connection that stays open, and is replaced once it turns out to be broken.
 */
final class Database implements AutoCloseable {

    private final @NotNull ConnectionProvider connections;
    private final @NotNull ReentrantLock lock = new ReentrantLock();
    private @Nullable Connection connection;

    Database(@NotNull ConnectionProvider connections) {
        this.connections = Objects.requireNonNull(connections, "connections");
    }

    /**
     * Runs work whose statements take effect one by one.
     */
    <T> T query(@NotNull Work<T> work) throws SQLException {
        lock.lock();
        try {
            Connection reused = connection;
            if (reused != null) {
                try {
                    return work.run(reused);
                } catch (SQLException exception) {
                    // Databases drop connections that are idle for long, which only shows on the next use.
                    disconnect();
                } catch (RuntimeException exception) {
                    disconnect();
                    throw exception;
                }
            }

            Connection opened = connections.open();
            connection = opened;
            try {
                return work.run(opened);
            } catch (SQLException | RuntimeException exception) {
                disconnect();
                throw exception;
            }
        } finally {
            lock.unlock();
        }
    }

    /**
     * Runs work whose statements take effect together, or not at all when it fails.
     */
    void update(@NotNull Update update) throws SQLException {
        query(current -> {
            current.setAutoCommit(false);
            update.run(current);
            current.commit();
            current.setAutoCommit(true);
            return null;
        });
    }

    @Override
    public void close() {
        // Work still running this late is stuck on an unreachable database, which must not hold up the shutdown.
        if (!lock.tryLock()) {
            return;
        }
        try {
            disconnect();
        } finally {
            lock.unlock();
        }
    }

    private void disconnect() {
        Connection broken = connection;
        connection = null;
        if (broken == null) {
            return;
        }
        try {
            broken.close();
        } catch (SQLException ignored) {
            // It is being thrown away either way.
        }
    }

    @FunctionalInterface
    interface Work<T> {

        T run(@NotNull Connection connection) throws SQLException;
    }

    @FunctionalInterface
    interface Update {

        void run(@NotNull Connection connection) throws SQLException;
    }
}
