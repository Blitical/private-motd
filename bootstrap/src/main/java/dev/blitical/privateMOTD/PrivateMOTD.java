package dev.blitical.privateMOTD;

import dev.blitical.privateMOTD.adapter.PingAdapter;
import dev.blitical.privateMOTD.adapter.bukkit.command.Commands;
import dev.blitical.privateMOTD.adapter.bukkit.config.BukkitYamlReader;
import dev.blitical.privateMOTD.adapter.bukkit.tracking.PlayerTracking;
import dev.blitical.privateMOTD.core.MinecraftVersion;
import dev.blitical.privateMOTD.core.PrivateMotdServices;
import dev.blitical.privateMOTD.core.address.KnownAddressRegistry;
import dev.blitical.privateMOTD.core.condition.ProfileSchedule;
import dev.blitical.privateMOTD.core.config.ConfigurationLoader;
import dev.blitical.privateMOTD.core.config.ConfigurationManager;
import dev.blitical.privateMOTD.core.config.ProfileSelector;
import dev.blitical.privateMOTD.core.login.LoginFilter;
import dev.blitical.privateMOTD.core.login.MojangUsernameLookup;
import dev.blitical.privateMOTD.core.message.MessageFormatter;
import dev.blitical.privateMOTD.core.ping.PingPlanner;
import dev.blitical.privateMOTD.core.player.PlayerDirectory;
import dev.blitical.privateMOTD.core.storage.Storage;
import dev.blitical.privateMOTD.core.storage.StorageException;
import dev.blitical.privateMOTD.core.text.TextRenderer;
import dev.blitical.privateMOTD.core.trust.ServerAccess;
import dev.blitical.privateMOTD.core.trust.TrustEvaluator;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;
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
    private @Nullable PlayerTracking tracking;
    private @Nullable PingAdapter adapter;
    private @Nullable MojangUsernameLookup usernameLookup;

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
        PlayerDirectory players = new PlayerDirectory(storage.players(), executor, getLogger());
        loadRecords(knownAddresses, players);

        ServerAccess serverAccess = new ServerAccess();
        TrustEvaluator trust = new TrustEvaluator(configuration, players, knownAddresses, serverAccess,
                System::currentTimeMillis);
        TextRenderer renderer = new TextRenderer(serverVersion.isAtLeast(1, 16, 0));
        MessageFormatter messages = new MessageFormatter(renderer);
        ProfileSchedule schedule = new ProfileSchedule(configuration, serverAccess, System::currentTimeMillis);
        MojangUsernameLookup lookup = new MojangUsernameLookup(configuration, getDescription().getVersion(),
                getLogger(), System::currentTimeMillis);
        usernameLookup = lookup;
        PrivateMotdServices services = PrivateMotdServices.builder()
                .configuration(configuration)
                .profiles(profiles)
                .messages(messages)
                .storage(storage)
                .knownAddresses(knownAddresses)
                .players(players)
                .serverAccess(serverAccess)
                .trust(trust)
                .schedule(schedule)
                .pings(new PingPlanner(configuration, trust, schedule, renderer))
                .logins(new LoginFilter(configuration, trust, serverAccess, players, lookup))
                .build();
        tracking = PlayerTracking.start(this, services);

        PingAdapter selectedAdapter = PingAdapterSelector.select(serverVersion);
        adapter = selectedAdapter;
        selectedAdapter.enable(this, services);

        PluginCommand command = Objects.requireNonNull(getCommand("privatemotd"), "plugin.yml command");
        String platform = selectedAdapter.name() + " (Minecraft " + serverVersion + ')';
        Commands.register(command, services, getDescription().getVersion(), platform);

        getLogger().info("Using the " + platform + " adapter with the \"" + configuration.activeProfile().name()
                + "\" profile");
    }

    @Override
    public void onDisable() {
        PingAdapter currentAdapter = adapter;
        if (currentAdapter != null) {
            currentAdapter.disable();
        }
        PlayerTracking currentTracking = tracking;
        if (currentTracking != null) {
            currentTracking.stop();
        }

        MojangUsernameLookup lookup = usernameLookup;
        if (lookup != null) {
            lookup.close();
        }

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

    private void loadRecords(@NotNull KnownAddressRegistry knownAddresses, @NotNull PlayerDirectory players) {
        try {
            knownAddresses.load();
            players.load();
        } catch (StorageException exception) {
            // Failing closed: without records nobody is trusted, which hides the MOTD rather than exposing it.
            getLogger().log(Level.SEVERE, "Could not load player records; only trusted addresses see the MOTD",
                    exception);
        }
    }
}
