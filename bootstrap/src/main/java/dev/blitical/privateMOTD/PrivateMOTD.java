package dev.blitical.privateMOTD;

import dev.blitical.privateMOTD.adapter.PingAdapter;
import dev.blitical.privateMOTD.core.MinecraftVersion;
import dev.blitical.privateMOTD.core.address.KnownAddressRegistry;
import dev.blitical.privateMOTD.core.storage.StorageException;
import dev.blitical.privateMOTD.core.storage.jdbc.DriverManagerConnectionProvider;
import dev.blitical.privateMOTD.core.storage.jdbc.JdbcKnownAddressRepository;
import dev.blitical.privateMOTD.core.storage.jdbc.SqlDialect;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.File;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;

public final class PrivateMOTD extends JavaPlugin {

    private static final long STORAGE_SHUTDOWN_SECONDS = 10;

    private @Nullable ExecutorService storageExecutor;

    @Override
    public void onEnable() {
        MinecraftVersion serverVersion = MinecraftVersion.parse(getServer().getBukkitVersion());
        PingAdapter adapter = PingAdapterSelector.select(serverVersion);

        adapter.enable(this, createKnownAddressRegistry());
        getLogger().info("Using the " + adapter.name() + " adapter for Minecraft " + serverVersion);
    }

    @Override
    public void onDisable() {
        ExecutorService executor = storageExecutor;
        if (executor == null) {
            return;
        }

        executor.shutdown();
        try {
            if (!executor.awaitTermination(STORAGE_SHUTDOWN_SECONDS, TimeUnit.SECONDS)) {
                getLogger().warning("Pending known-address writes were dropped on shutdown");
            }
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
        }
    }

    private @NotNull KnownAddressRegistry createKnownAddressRegistry() {
        File dataFolder = getDataFolder();
        if (!dataFolder.isDirectory() && !dataFolder.mkdirs()) {
            getLogger().severe("Could not create " + dataFolder);
        }

        ExecutorService executor = Executors.newSingleThreadExecutor(task -> new Thread(task, "PrivateMOTD Storage"));
        storageExecutor = executor;

        DriverManagerConnectionProvider connections =
                DriverManagerConnectionProvider.sqlite(new File(dataFolder, "known-addresses.db"));
        JdbcKnownAddressRepository repository = new JdbcKnownAddressRepository(connections, SqlDialect.SQLITE);
        KnownAddressRegistry registry = new KnownAddressRegistry(repository, executor, getLogger());

        try {
            registry.load();
        } catch (StorageException exception) {
            // Failing closed: an empty registry hides the MOTD from everyone rather than exposing it.
            getLogger().log(Level.SEVERE, "Could not load known addresses; the MOTD stays hidden from everyone",
                    exception);
        }
        return registry;
    }
}
