package com.xg7plugins.spigot.server;

import com.xg7plugins.api.plugin.CorePlugin;
import com.xg7plugins.api.server.NetworkMessenger;
import com.xg7plugins.spigot.platform.BukkitPlatform;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.plugin.messaging.PluginMessageListener;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

public class BungeeCordNetworkMessenger implements NetworkMessenger {

    private static final String BUNGEECORD_CHANNEL = BukkitServerConnector.BUNGEECORD_CHANNEL;
    private static final int MAX_PAYLOAD_SIZE = 32700;

    private final BukkitPlatform platform;
    private final JavaPlugin hostPlugin;
    private final Map<String, CopyOnWriteArrayList<Consumer<String>>> listeners = new ConcurrentHashMap<>();
    private final PluginMessageListener messageListener;

    private volatile boolean available;
    private volatile boolean shutdown;

    public BungeeCordNetworkMessenger(BukkitPlatform platform) {
        this.platform = platform;
        this.hostPlugin = platform.getCore() != null && platform.getCore().getHost() != null
                ? platform.getCore().getHost().getHandle(JavaPlugin.class)
                : null;

        this.messageListener = (channel, player, message) -> {
            CopyOnWriteArrayList<Consumer<String>> channelListeners = listeners.get(channel);
            if (channelListeners == null) return;

            String payload = new String(message, StandardCharsets.UTF_8);
            for (Consumer<String> listener : channelListeners) {
                try {
                    listener.accept(payload);
                } catch (Throwable t) {
                    warn("Network message listener failed on channel '" + channel + "'", t);
                }
            }
        };

        this.available = hostPlugin != null && isBungeeCordEnabled() && registerOutgoing();
    }

    private static boolean isBungeeCordEnabled() {
        try {
            return Bukkit.spigot().getConfig().getBoolean("settings.bungeecord", false);
        } catch (Throwable ignored) {
            return false;
        }
    }

    private boolean registerOutgoing() {
        try {
            Bukkit.getMessenger().registerOutgoingPluginChannel(hostPlugin, BUNGEECORD_CHANNEL);
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    @Override
    public void publish(String channel, String payload) {
        if (!isAvailable() || channel == null || channel.trim().isEmpty() || payload == null) return;

        Runnable send = () -> sendNow(channel, payload);
        if (Bukkit.isPrimaryThread()) {
            send.run();
            return;
        }

        CorePlugin core = platform.getCore();
        if (core == null || core.getHost() == null) return;
        try {
            platform.getScheduler().runSync(core.getHost(), send);
        } catch (Throwable t) {
            warn("Failed to schedule network publish on channel '" + channel + "'", t);
        }
    }

    private void sendNow(String channel, String payload) {
        if (!isAvailable() || hostPlugin == null || !hostPlugin.isEnabled()) return;

        Player carrier = null;
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (player != null && player.isOnline()) {
                carrier = player;
                break;
            }
        }
        if (carrier == null) return;

        byte[] data = payload.getBytes(StandardCharsets.UTF_8);
        if (data.length > MAX_PAYLOAD_SIZE) {
            warn("Network payload on channel '" + channel + "' exceeds BungeeCord limit", null);
            return;
        }

        try {
            ByteArrayOutputStream byteArray = new ByteArrayOutputStream();
            DataOutputStream output = new DataOutputStream(byteArray);
            output.writeUTF("Forward");
            output.writeUTF("ALL");
            output.writeUTF(channel);
            output.writeShort(data.length);
            output.write(data);
            output.flush();

            carrier.sendPluginMessage(hostPlugin, BUNGEECORD_CHANNEL, byteArray.toByteArray());
        } catch (IOException e) {
            warn("Failed to publish network message on channel '" + channel + "'", e);
        }
    }

    @Override
    public synchronized void subscribe(String channel, Consumer<String> listener) {
        if (!isAvailable() || channel == null || channel.trim().isEmpty() || listener == null) return;

        CopyOnWriteArrayList<Consumer<String>> channelListeners = listeners.get(channel);
        if (channelListeners == null) {
            try {
                Bukkit.getMessenger().registerIncomingPluginChannel(hostPlugin, channel, messageListener);
            } catch (Throwable t) {
                warn("Failed to register incoming plugin channel '" + channel + "'", t);
                return;
            }
            channelListeners = new CopyOnWriteArrayList<>();
            listeners.put(channel, channelListeners);
        }
        channelListeners.add(listener);
    }

    @Override
    public synchronized void unsubscribe(String channel) {
        if (channel == null) return;
        listeners.remove(channel);

        if (hostPlugin == null) return;
        try {
            Bukkit.getMessenger().unregisterIncomingPluginChannel(hostPlugin, channel, messageListener);
        } catch (Throwable ignored) {
        }
    }

    @Override
    public boolean isAvailable() {
        return available && !shutdown && hostPlugin != null && hostPlugin.isEnabled();
    }

    @Override
    public synchronized void shutdown() {
        if (shutdown) return;
        shutdown = true;
        available = false;

        if (hostPlugin != null) {
            for (String channel : listeners.keySet()) {
                try {
                    Bukkit.getMessenger().unregisterIncomingPluginChannel(hostPlugin, channel, messageListener);
                } catch (Throwable ignored) {
                }
            }
            try {
                Bukkit.getMessenger().unregisterOutgoingPluginChannel(hostPlugin, BUNGEECORD_CHANNEL);
            } catch (Throwable ignored) {
            }
        }
        listeners.clear();
    }

    private void warn(String message, Throwable throwable) {
        if (platform.getCore() == null) return;
        platform.getCore().getPluginLogger().warn("network",
                message + (throwable != null && throwable.getMessage() != null ? ": " + throwable.getMessage() : ""));
    }
}
