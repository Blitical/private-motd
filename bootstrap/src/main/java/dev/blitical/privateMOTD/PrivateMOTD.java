package dev.blitical.privateMOTD;

import dev.blitical.privateMOTD.adapter.PingAdapter;
import dev.blitical.privateMOTD.adapter.bukkit.config.BukkitYamlReader;
import dev.blitical.privateMOTD.core.MinecraftVersion;
import dev.blitical.privateMOTD.core.PrivateMotdServices;
import dev.blitical.privateMOTD.core.address.KnownAddressRegistry;
import dev.blitical.privateMOTD.core.address.KnownAddressRepository;
import dev.blitical.privateMOTD.core.config.ConfigurationLoader;
import dev.blitical.privateMOTD.core.config.ConfigurationManager;
import dev.blitical.privateMOTD.core.config.settings.StorageSettings;
import dev.blitical.privateMOTD.core.storage.StorageException;
import dev.blitical.privateMOTD.core.storage.jdbc.KnownAddressRepositories;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.nio.file.Path;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.logging.Level;

public final class PrivateMOTD extends JavaPlugin {

    private static final long STORAGE_SHUTDOWN_SECONDS = 10;

    private @Nullable ExecutorService storageExecutor;

    @Override
    public void onEnable() {
        Path dataFolder = getDataFolder().toPath();
        ConfigurationLoader loader = new ConfigurationLoader(dataFolder, new BukkitYamlReader(), getLogger());
        ConfigurationManager configuration = new ConfigurationManager(loader, getLogger());
        configuration.load(null);

        StorageSettings storage = configuration.settings().storage();
        KnownAddressRegistry knownAddresses = createKnownAddressRegistry(storage, dataFolder);
        PrivateMotdServices services = new PrivateMotdServices(configuration, knownAddresses);

        MinecraftVersion serverVersion = MinecraftVersion.parse(getServer().getBukkitVersion());
        PingAdapter adapter = PingAdapterSelector.select(serverVersion);
        adapter.enable(this, services);

        getLogger().info("Using the " + adapter.name() + " adapter for Minecraft " + serverVersion
                + " with the \"" + configuration.activeProfile().name() + "\" profile");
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

    private @NotNull KnownAddressRegistry createKnownAddressRegistry(@NotNull StorageSettings storage,
            @NotNull Path dataFolder) {
        ExecutorService executor = Executors.newSingleThreadExecutor(task -> new Thread(task, "PrivateMOTD Storage"));
        storageExecutor = executor;

        KnownAddressRepository repository;
        try {
            repository = KnownAddressRepositories.create(storage, dataFolder);
        } catch (IllegalStateException exception) {
            getLogger().log(Level.SEVERE, "Could not use " + storage.type() + " storage, so SQLite is used instead",
                    exception);
            repository = KnownAddressRepositories.sqlite(dataFolder);
        }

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
