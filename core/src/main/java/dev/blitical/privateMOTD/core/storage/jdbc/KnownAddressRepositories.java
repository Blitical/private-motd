package dev.blitical.privateMOTD.core.storage.jdbc;

import dev.blitical.privateMOTD.core.address.KnownAddressRepository;
import dev.blitical.privateMOTD.core.config.settings.MySqlSettings;
import dev.blitical.privateMOTD.core.config.settings.StorageSettings;
import org.jetbrains.annotations.NotNull;

import java.nio.file.Path;
import java.util.Objects;

public final class KnownAddressRepositories {

    private static final String SQLITE_FILE = "known-addresses.db";

    private KnownAddressRepositories() {
    }

    /**
     * @throws IllegalStateException when the server bundles no driver for the configured database
     */
    public static @NotNull KnownAddressRepository create(@NotNull StorageSettings settings, @NotNull Path dataFolder) {
        Objects.requireNonNull(settings, "settings");
        Objects.requireNonNull(dataFolder, "dataFolder");

        switch (settings.type()) {
            case SQLITE:
                return sqlite(dataFolder);
            case MYSQL:
                MySqlSettings mysql = Objects.requireNonNull(settings.mysql(), "mysql");
                DriverManagerConnectionProvider connections = DriverManagerConnectionProvider.mysql(mysql.host(),
                        mysql.port(), mysql.database(), mysql.username(), mysql.password());
                return new JdbcKnownAddressRepository(connections, SqlDialect.MYSQL);
            default:
                throw new IllegalStateException("Unsupported storage type " + settings.type());
        }
    }

    public static @NotNull KnownAddressRepository sqlite(@NotNull Path dataFolder) {
        Objects.requireNonNull(dataFolder, "dataFolder");
        DriverManagerConnectionProvider connections =
                DriverManagerConnectionProvider.sqlite(dataFolder.resolve(SQLITE_FILE).toFile());
        return new JdbcKnownAddressRepository(connections, SqlDialect.SQLITE);
    }
}
