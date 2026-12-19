package com.xg7plugins.modules.cache.network;

import com.xg7plugins.api.plugin.CorePlugin;
import com.xg7plugins.api.server.NetworkMessenger;
import com.xg7plugins.modules.cache.RedisConfig;
import redis.clients.jedis.Jedis;
import redis.clients.jedis.JedisPool;
import redis.clients.jedis.JedisPubSub;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;
import java.util.function.Consumer;
import java.util.function.Supplier;

public class RedisNetworkMessenger implements NetworkMessenger {

    private final Supplier<JedisPool> poolSupplier;
    private final Supplier<RedisConfig> configSupplier;
    private final Map<String, ChannelSubscription> subscriptions = new ConcurrentHashMap<>();
    private final ExecutorService publisher = Executors.newSingleThreadExecutor(runnable -> {
        Thread thread = new Thread(runnable, "redis-publisher");
        thread.setDaemon(true);
        return thread;
    });

    private volatile boolean shutdown;

    public RedisNetworkMessenger(Supplier<JedisPool> poolSupplier, Supplier<RedisConfig> configSupplier) {
        this.poolSupplier = poolSupplier;
        this.configSupplier = configSupplier;
    }

    @Override
    public boolean isAvailable() {
        if (shutdown) return false;
        RedisConfig config = configSupplier.get();
        if (config == null || !config.isValid()) return false;
        JedisPool pool = poolSupplier.get();
        return pool != null && !pool.isClosed();
    }

    @Override
    public void publish(String channel, String payload) {
        if (shutdown || channel == null || channel.trim().isEmpty() || payload == null || !isAvailable()) return;

        try {
            publisher.submit(() -> {
                if (shutdown || !isAvailable()) return;

                JedisPool pool = poolSupplier.get();
                if (pool == null || pool.isClosed()) return;

                try (Jedis jedis = pool.getResource()) {
                    jedis.publish(channel, payload);
                } catch (Throwable t) {
                    warn("Failed to publish to Redis channel '" + channel + "'", t);
                }
            });
        } catch (RejectedExecutionException ignored) {
        }
    }

    @Override
    public synchronized void subscribe(String channel, Consumer<String> listener) {
        if (shutdown || channel == null || channel.trim().isEmpty() || listener == null) return;

        ChannelSubscription subscription = subscriptions.computeIfAbsent(channel, ChannelSubscription::new);
        subscription.listeners.add(listener);

        if (isAvailable()) startSession(subscription);
    }

    @Override
    public synchronized void unsubscribe(String channel) {
        if (channel == null) return;

        ChannelSubscription subscription = subscriptions.remove(channel);
        if (subscription == null) return;

        stopSession(subscription);
        subscription.listeners.clear();
    }

    public synchronized void refresh() {
        if (shutdown) return;

        if (!isAvailable()) {
            stopSessions();
            return;
        }

        for (ChannelSubscription subscription : subscriptions.values()) {
            if (!subscription.listeners.isEmpty()) startSession(subscription);
        }
    }

    public synchronized void stopSessions() {
        for (ChannelSubscription subscription : subscriptions.values()) {
            stopSession(subscription);
        }
    }

    @Override
    public synchronized void shutdown() {
        if (shutdown) return;
        shutdown = true;

        stopSessions();
        subscriptions.clear();
        publisher.shutdownNow();
    }

    private void startSession(ChannelSubscription subscription) {
        if (shutdown || !isAvailable() || subscription.listeners.isEmpty()) return;

        Session current = subscription.session;
        if (current != null && current.active) return;

        Session session = new Session(subscription);
        subscription.session = session;

        Thread thread = new Thread(() -> runSession(session), "7Core-RedisSub-" + subscription.channel);
        thread.setDaemon(true);
        session.thread = thread;
        thread.start();
    }

    private void runSession(Session session) {
        JedisPool pool = poolSupplier.get();
        if (pool == null || pool.isClosed()) {
            finishSession(session);
            return;
        }

        try (Jedis jedis = pool.getResource()) {
            session.jedis = jedis;
            if (session.active) {
                jedis.subscribe(session.pubSub, session.subscription.channel);
            }
        } catch (Throwable t) {
            if (session.active && !shutdown) {
                warn("Redis subscription failed on channel '" + session.subscription.channel + "'", t);
            }
        } finally {
            session.jedis = null;
            finishSession(session);
        }
    }

    private void finishSession(Session session) {
        session.active = false;
        if (session.subscription.session == session) {
            session.subscription.session = null;
        }
    }

    private void stopSession(ChannelSubscription subscription) {
        Session session = subscription.session;
        if (session == null) return;

        subscription.session = null;
        session.active = false;

        try {
            session.pubSub.unsubscribe();
        } catch (Throwable ignored) {
        }

        Thread thread = session.thread;
        if (thread == null || thread == Thread.currentThread()) return;

        thread.interrupt();
        try {
            thread.join(500L);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        if (thread.isAlive()) {
            Jedis jedis = session.jedis;
            if (jedis != null) {
                try {
                    jedis.close();
                } catch (Throwable ignored) {
                }
            }
        }
    }

    private void dispatch(ChannelSubscription subscription, String message) {
        for (Consumer<String> listener : subscription.listeners) {
            try {
                listener.accept(message);
            } catch (Throwable t) {
                warn("Redis message listener failed on channel '" + subscription.channel + "'", t);
            }
        }
    }

    private void warn(String message, Throwable throwable) {
        if (!CorePlugin.isInitialized()) return;
        CorePlugin.get().getPluginLogger().warn("network",
                message + (throwable != null && throwable.getMessage() != null ? ": " + throwable.getMessage() : ""));
    }

    private final class ChannelSubscription {
        private final String channel;
        private final CopyOnWriteArrayList<Consumer<String>> listeners = new CopyOnWriteArrayList<>();
        private volatile Session session;

        private ChannelSubscription(String channel) {
            this.channel = channel;
        }
    }

    private final class Session {
        private final ChannelSubscription subscription;
        private final JedisPubSub pubSub;
        private volatile Jedis jedis;
        private volatile Thread thread;
        private volatile boolean active = true;

        private Session(ChannelSubscription subscription) {
            this.subscription = subscription;
            this.pubSub = new JedisPubSub() {
                @Override
                public void onMessage(String channel, String message) {
                    if (subscription.channel.equals(channel)) {
                        dispatch(subscription, message);
                    }
                }
            };
        }
    }
}
