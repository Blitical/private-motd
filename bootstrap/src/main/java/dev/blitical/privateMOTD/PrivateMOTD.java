package dev.blitical.privateMOTD;

import dev.blitical.privateMOTD.adapter.PingAdapter;
import dev.blitical.privateMOTD.adapter.bukkit.command.Commands;
import dev.blitical.privateMOTD.adapter.bukkit.config.BukkitYamlReader;
import dev.blitical.privateMOTD.core.MinecraftVersion;
import dev.blitical.privateMOTD.core.PrivateMotdServices;
import dev.blitical.privateMOTD.core.address.KnownAddressRegistry;
import dev.blitical.privateMOTD.core.config.ConfigurationLoader;
import dev.blitical.privateMOTD.core.config.ConfigurationManager;
import dev.blitical.privateMOTD.core.config.ProfileSelector;
import dev.blitical.privateMOTD.core.message.MessageFormatter;
import dev.blitical.privateMOTD.core.storage.Storage;
import dev.blitical.privateMOTD.core.storage.StorageException;
import dev.blitical.privateMOTD.core.text.TextRenderer;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.Nullable;

import java.nio.file.Path;
import java.util.Objects;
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
        MinecraftVersion serverVersion = MinecraftVersion.parse(getServer().getBukkitVersion());
        ExecutorService executor = Executors.newSingleThreadExecutor(task -> new Thread(task, "PrivateMOTD Storage"));
        storageExecutor = executor;

        ConfigurationLoader loader = new ConfigurationLoader(dataFolder, new BukkitYamlReader(), getLogger());
        ConfigurationManager configuration = new ConfigurationManager(loader, getLogger());
        configuration.load(null);

        Storage storage = StorageSetup.open(configuration.settings().storage(), dataFolder, getLogger());
        ProfileSelector profiles = new ProfileSelector(configuration, storage.pluginState(), executor, getLogger());
        profiles.restore();

        KnownAddressRegistry knownAddresses = new KnownAddressRegistry(storage.knownAddresses(), executor,
                getLogger());
        loadKnownAddresses(knownAddresses);

        MessageFormatter messages = new MessageFormatter(new TextRenderer(serverVersion.isAtLeast(1, 16, 0)));
        PrivateMotdServices services = new PrivateMotdServices(configuration, profiles, messages, storage,
                knownAddresses);

        PingAdapter adapter = PingAdapterSelector.select(serverVersion);
        adapter.enable(this, services);

        PluginCommand command = Objects.requireNonNull(getCommand("privatemotd"), "plugin.yml command");
        String platform = adapter.name() + " (Minecraft " + serverVersion + ')';
        Commands.register(command, services, getDescription().getVersion(), platform);

        getLogger().info("Using the " + platform + " adapter with the \"" + configuration.activeProfile().name()
                + "\" profile");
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
                getLogger().warning("Pending storage writes were dropped on shutdown");
            }
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
        }
    }

    private void loadKnownAddresses(KnownAddressRegistry knownAddresses) {
        try {
            knownAddresses.load();
        } catch (StorageException exception) {
            // Failing closed: an empty registry hides the MOTD from everyone rather than exposing it.
            getLogger().log(Level.SEVERE, "Could not load known addresses; the MOTD stays hidden from everyone",
                    exception);
        }
    }
}
