package dev.blitical.privateMOTD.core.storage.jdbc;

import org.jetbrains.annotations.NotNull;

import java.sql.Connection;
import java.sql.SQLException;

@FunctionalInterface
public interface ConnectionProvider {

    @NotNull Connection open() throws SQLException;
}
