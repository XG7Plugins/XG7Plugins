package com.xg7plugins.spigot.server;

import com.xg7plugins.api.module.Module;
import com.xg7plugins.api.plugin.CorePlugin;
import com.xg7plugins.api.server.NetworkMessenger;
import com.xg7plugins.spigot.platform.BukkitPlatform;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Consumer;

public class PlatformNetworkMessenger implements NetworkMessenger {

    private final BukkitPlatform platform;
    private final Map<String, CopyOnWriteArrayList<Consumer<String>>> listeners = new ConcurrentHashMap<>();

    private BungeeCordNetworkMessenger bungeeMessenger;
    private NetworkMessenger activeBackend;
    private boolean shutdown;

    public PlatformNetworkMessenger(BukkitPlatform platform) {
        this.platform = platform;
    }

    private NetworkMessenger resolveBackend() {
        CorePlugin core = platform.getCore();
        if (core != null) {
            Optional<Module> cacheModule = core.getModule("cache");
            if (cacheModule.isPresent() && cacheModule.get() instanceof NetworkMessenger) {
                NetworkMessenger redis = (NetworkMessenger) cacheModule.get();
                if (redis.isAvailable()) return redis;
            }
        }

        if (bungeeMessenger == null) {
            bungeeMessenger = new BungeeCordNetworkMessenger(platform);
        }
        return bungeeMessenger.isAvailable() ? bungeeMessenger : null;
    }

    private void syncBackend() {
        if (shutdown) {
            activeBackend = null;
            return;
        }

        NetworkMessenger resolved = resolveBackend();
        if (resolved == activeBackend) return;

        NetworkMessenger previous = activeBackend;
        activeBackend = resolved;

        if (previous != null) {
            for (String channel : listeners.keySet()) {
                try {
                    previous.unsubscribe(channel);
                } catch (Throwable ignored) {
                }
            }
        }

        if (resolved != null) {
            for (String channel : listeners.keySet()) {
                try {
                    resolved.subscribe(channel, payload -> dispatch(channel, payload));
                } catch (Throwable ignored) {
                }
            }
        }
    }

    private void dispatch(String channel, String payload) {
        CopyOnWriteArrayList<Consumer<String>> channelListeners = listeners.get(channel);
        if (channelListeners == null) return;

        for (Consumer<String> listener : channelListeners) {
            try {
                listener.accept(payload);
            } catch (Throwable t) {
                if (platform.getCore() != null) {
                    platform.getCore().getPluginLogger().warn("network",
                            "Network message listener failed on channel '" + channel + "': " + t.getMessage());
                }
            }
        }
    }

    @Override
    public synchronized void publish(String channel, String payload) {
        if (shutdown || channel == null || channel.trim().isEmpty()) return;
        syncBackend();
        if (activeBackend == null) return;

        try {
            activeBackend.publish(channel, payload);
        } catch (Throwable t) {
            if (platform.getCore() != null) {
                platform.getCore().getPluginLogger().warn("network",
                        "Failed to publish network message on channel '" + channel + "': " + t.getMessage());
            }
        }
    }

    @Override
    public synchronized void subscribe(String channel, Consumer<String> listener) {
        if (shutdown || channel == null || channel.trim().isEmpty() || listener == null) return;

        boolean newChannel = !listeners.containsKey(channel);
        listeners.computeIfAbsent(channel, key -> new CopyOnWriteArrayList<>()).add(listener);

        NetworkMessenger previousBackend = activeBackend;
        syncBackend();

        if (newChannel && activeBackend != null && activeBackend == previousBackend) {
            try {
                activeBackend.subscribe(channel, payload -> dispatch(channel, payload));
            } catch (Throwable ignored) {
            }
        }
    }

    @Override
    public synchronized void unsubscribe(String channel) {
        if (channel == null) return;
        listeners.remove(channel);

        if (activeBackend != null) {
            try {
                activeBackend.unsubscribe(channel);
            } catch (Throwable ignored) {
            }
        }
    }

    @Override
    public synchronized boolean isAvailable() {
        if (shutdown) return false;
        syncBackend();
        return activeBackend != null && activeBackend.isAvailable();
    }

    @Override
    public synchronized void shutdown() {
        if (shutdown) return;
        shutdown = true;

        if (activeBackend != null) {
            for (String channel : listeners.keySet()) {
                try {
                    activeBackend.unsubscribe(channel);
                } catch (Throwable ignored) {
                }
            }
        }
        activeBackend = null;
        listeners.clear();

        if (bungeeMessenger != null) {
            bungeeMessenger.shutdown();
            bungeeMessenger = null;
        }
    }
}
