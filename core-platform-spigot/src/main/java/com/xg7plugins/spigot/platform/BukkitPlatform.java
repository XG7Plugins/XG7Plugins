package com.xg7plugins.spigot.platform;

import com.xg7plugins.api.actor.OfflinePlatformPlayer;
import com.xg7plugins.api.platform.Platform;
import com.xg7plugins.api.platform.PlatformType;
import com.xg7plugins.api.actor.CommandActor;
import com.xg7plugins.api.actor.PlatformPlayer;
import com.xg7plugins.api.plugin.CorePlugin;
import com.xg7plugins.api.plugin.Plugin;
import com.xg7plugins.api.server.MinecraftVersion;
import com.xg7plugins.api.server.NetworkMessenger;
import com.xg7plugins.api.server.ServerConnector;
import com.xg7plugins.api.server.ServerInfo;
import com.xg7plugins.api.tasks.PlatformScheduler;
import com.xg7plugins.api.text.Text;
import com.xg7plugins.api.text.TextProvider;
import com.xg7plugins.api.text.processor.impl.ActorProcessor;
import com.xg7plugins.api.text.processor.impl.CommandTextProcessor;
import com.xg7plugins.api.text.processor.impl.ConditionProcessor;
import com.xg7plugins.api.text.processor.impl.TimeProcessor;
import com.xg7plugins.api.text.sender.impl.ActionBarSender;
import com.xg7plugins.api.text.sender.impl.ChatSender;
import com.xg7plugins.api.text.sender.impl.TitleSender;
import com.xg7plugins.api.utils.reflection.ReflectionClass;
import com.xg7plugins.api.utils.reflection.ReflectionObject;
import com.xg7plugins.spigot.actor.BukkitCommandActor;
import com.xg7plugins.spigot.actor.BukkitOfflinePlatformPlayer;
import com.xg7plugins.spigot.actor.BukkitPlayerRegistry;
import com.xg7plugins.spigot.command.BukkitCommandRegistrar;
import com.xg7plugins.spigot.dependency.BukkitPluginHandler;
import com.xg7plugins.spigot.event.BukkitEventBus;
import com.xg7plugins.spigot.event.conditions.ConfigEventCondition;
import com.xg7plugins.spigot.event.conditions.PermissionCondition;
import com.xg7plugins.spigot.event.listener.BukkitConnectionListener;
import com.xg7plugins.spigot.event.listener.BukkitCooldownListener;
import com.xg7plugins.spigot.event.listener.BukkitWarmupListener;
import com.xg7plugins.spigot.text.processor.PlaceholderAPIProcessor;
import com.xg7plugins.spigot.text.serializer.AdventureTextSerializer;
import com.xg7plugins.spigot.text.serializer.LegacyTextSerializer;
import com.xg7plugins.spigot.scheduler.BukkitPlatformScheduler;
import com.xg7plugins.spigot.server.BukkitServerConnector;
import com.xg7plugins.spigot.server.PlatformNetworkMessenger;
import com.xg7plugins.spigot.utils.BukkitMetrics;
import lombok.Getter;
import lombok.Setter;
import net.kyori.adventure.key.Key;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

@Getter
public class BukkitPlatform implements Platform {

    @Getter
    private CorePlugin core;
    private final MinecraftVersion minecraftVersion = resolveVersion();

    private CommandActor consoleActor;

    private final BukkitEventBus eventBus = new BukkitEventBus();
    private final BukkitPlatformAdapter platformAdapter = new BukkitPlatformAdapter();
    private final BukkitPlayerRegistry playerRegistry = new BukkitPlayerRegistry(this);
    private final TextProvider textProvider = new TextProvider(this);
    private final BukkitCommandRegistrar commandRegistrar = new BukkitCommandRegistrar();
    private final BukkitPlatformScheduler scheduler = new BukkitPlatformScheduler(this);
    private final BukkitPluginHandler pluginHandler = new BukkitPluginHandler(this);

    @Setter
    private volatile ServerInfo serverInfo;
    private volatile ServerConnector serverConnector;
    private volatile NetworkMessenger networkMessenger;

    @Override
    public PlatformType getPlatformType() {
        return PlatformType.PAPER_SPIGOT;
    }

    @Override
    public ServerInfo getDefaultServerInfo() {
        return new ServerInfo(Bukkit.getServer().getName(), Bukkit.getIp(), Bukkit.getPort(), getPlatformType());
    }

    @Override
    public ServerConnector getServerConnector() {
        if (serverConnector == null && core != null && core.getHost() != null) {
            serverConnector = new BukkitServerConnector(core.getHost().getHandle(JavaPlugin.class));
        }
        return serverConnector;
    }

    @Override
    public NetworkMessenger getNetworkMessenger() {
        if (networkMessenger == null) {
            synchronized (this) {
                if (networkMessenger == null) {
                    networkMessenger = new PlatformNetworkMessenger(this);
                }
            }
        }
        return networkMessenger;
    }

    @Override
    public PlatformScheduler getScheduler() {
        return scheduler;
    }

    @Override
    public void onPluginDisable(Plugin plugin) {
        commandRegistrar.unregisterAll(plugin);
        if (core != null && core.isHost(plugin) && networkMessenger != null) {
            networkMessenger.shutdown();
        }
    }

    @Override
    public void broadcastMessage(Text text, boolean processActor) {
        if (text == null) return;
        if (!processActor) {
            Bukkit.broadcastMessage(text.processFor(core.getHost()).getText());
            return;
        }

        getOnlinePlayers().forEach(p -> text.processFor(core.getHost(), p).send(p));

        text.processFor(core.getHost(), consoleActor).send(consoleActor);
    }

    @Override
    public void initialize(CorePlugin plugin) {
        this.core = plugin;

        plugin.getPluginLogger().info("load", "Initializing platform: " + getPlatformType().name());

        plugin.getPluginLogger().info("load", "Loading event conditions...");
        eventBus.registerEventCondition(new PermissionCondition());

        plugin.getPluginLogger().info("load", "Loading text providers...");

        textProvider.setSerializer(ReflectionClass.exists("net.kyori.adventure.text.Component") ? new AdventureTextSerializer() : new LegacyTextSerializer());

        textProvider.registerSender(new ChatSender());
        textProvider.registerSender(new ActionBarSender());
        textProvider.registerSender(new TitleSender());

        textProvider.registerProcessor(new ActorProcessor());
        textProvider.registerProcessor(new ConditionProcessor());
        textProvider.registerProcessor(new TimeProcessor());
        textProvider.registerProcessor(new CommandTextProcessor());

        if (Bukkit.getPluginManager().isPluginEnabled("PlaceholderAPI")) {
            textProvider.registerProcessor(new PlaceholderAPIProcessor());
        }
    }

    @Override
    public void enable() {
        core.getPluginLogger().info("load", "Enabling platform: " + getPlatformType().name());

        core.getPluginLogger().info("load", "Registering online players...");
        playerRegistry.loadOnlinePlayers(Bukkit.getOnlinePlayers());

        core.getPluginLogger().info("load", "Registering platform listeners...");
        eventBus.registerListener(core.getHost(), new BukkitConnectionListener(this));
        eventBus.registerListener(core.getHost(), new BukkitWarmupListener(this));
        eventBus.registerListener(core.getHost(), new BukkitCooldownListener(this));

        core.getPluginLogger().info("load", "Registering listener conditions...");
        if (core.getModule("config").isPresent()) eventBus.registerEventCondition(new ConfigEventCondition());

        core.getPluginLogger().info("load", "Initializing server connector...");
        serverConnector = new BukkitServerConnector(core.getHost().getHandle(JavaPlugin.class));
    }

    @Override
    public void onPluginLoad(Plugin plugin) {
        plugin.getPluginLogger().info("load", "Loading metrics...");

        BukkitMetrics.loadBukkitMetrics(plugin.getHandle(JavaPlugin.class), plugin.getMetadata().metricsId());
    }

    @Override
    public void onPluginEnable(Plugin plugin) {
        if (core == null || !core.isHost(plugin)) return;
    }

    @Override
    public CommandActor getConsoleActor() {
        if (consoleActor != null) return consoleActor;
        this.consoleActor = new BukkitCommandActor(Bukkit.getConsoleSender());
        return consoleActor;
    }

    @Override
    @NotNull
    public PlatformPlayer getPlayer(Object player) {
        if (!(player instanceof Player)) throw new IllegalArgumentException("Object should be a Bukkit Player!");
        Player bukkitPlayer = (Player) player;
        return playerRegistry.get(bukkitPlayer.getUniqueId());
    }

    @Override
    public PlatformPlayer getPlayer(String name) {
        Player bukkitPlayer = Bukkit.getPlayer(name);
        if (bukkitPlayer == null) return null;
        return playerRegistry.get(bukkitPlayer.getUniqueId());
    }

    @Override
    @NotNull
    public OfflinePlatformPlayer getOfflinePlatformPlayer(Object player) {
        if (!(player instanceof OfflinePlayer)) throw new IllegalArgumentException("Object should be a Bukkit OfflinePlayer!");
        OfflinePlayer offlinePlayer = (OfflinePlayer) player;
        return offlinePlayer.isOnline() ? getPlayer(offlinePlayer.getUniqueId()) : new BukkitOfflinePlatformPlayer(offlinePlayer);
    }

    @Override
    public @NotNull OfflinePlatformPlayer getOfflinePlatformPlayer(String name) {
        OfflinePlayer offlinePlayer = Bukkit.getOfflinePlayer(name);
        return offlinePlayer.isOnline() ? getPlayer(offlinePlayer.getUniqueId()) : new BukkitOfflinePlatformPlayer(offlinePlayer);
    }

    @Override
    public @NotNull OfflinePlatformPlayer getOfflinePlatformPlayer(UUID id) {
        OfflinePlayer offlinePlayer = Bukkit.getOfflinePlayer(id);
        return offlinePlayer.isOnline() ? getPlayer(offlinePlayer.getUniqueId()) : new BukkitOfflinePlatformPlayer(offlinePlayer);
    }

    public static boolean isFolia() {
        try {

            Key key = Key.key("papermc", "folia");

            return ReflectionClass.of("io.papermc.paper.ServerBuildInfo")
                    .getMethod("buildInfo")
                    .invokeToRObject()
                    .getMethod("isBrandCompatible", Key.class)
                    .invoke(key);
        } catch (Throwable t) {
            return false;
        }
    }

    public static boolean isPaper() {
        return ReflectionClass.exists("com.destroystokyo.paper.PaperConfig") || ReflectionClass.exists("io.papermc.paper.configuration.Configuration");
    }

    private static MinecraftVersion resolveVersion() {
        String raw = Bukkit.getBukkitVersion().split("-")[0];

        Integer protocol = tryPacketEvents();

        if (protocol == null) protocol = trySharedConstants();

        if (protocol == null) protocol = MinecraftVersion.PROTOCOL_MAP.getOrDefault(raw, -1);

        return MinecraftVersion.of(raw, protocol);
    }

    private static Integer trySharedConstants() {
        try {
            Object result = ReflectionClass.of("net.minecraft.SharedConstants")
                    .getMethod("getProtocolVersion")
                    .invoke();
            if (result instanceof Integer) return (Integer) result;
        } catch (Throwable ignored) {}

        try {
            String serverPkg = Bukkit.getServer().getClass().getPackage().getName();
            String nmsVersion = serverPkg.substring(serverPkg.lastIndexOf('.') + 1);

            Object gameVersion = ReflectionClass.of("net.minecraft.server." + nmsVersion + ".SharedConstants")
                    .getMethod("a")
                    .invoke();

            if (gameVersion != null) {
                Object result = ReflectionClass.of(gameVersion.getClass())
                        .getMethod("getProtocolVersion")
                        .invoke(gameVersion);
                if (result instanceof Integer) return (Integer) result;
            }
        } catch (Throwable ignored) {}

        return null;
    }

    private static Integer tryPacketEvents() {

        if (!ReflectionClass.exists("com.github.retrooper.packetevents.PacketEvents")) return null;

        ReflectionObject api = ReflectionClass.of("com.github.retrooper.packetevents.PacketEvents")
                .getMethod("getAPI")
                .invokeToRObject();

        return api.getMethod("getServerManager")
                .invokeToRObject()
                .getMethod("getVersion")
                .invokeToRObject()
                .getMethod("getProtocolVersion")
                .invoke();
    }
}
