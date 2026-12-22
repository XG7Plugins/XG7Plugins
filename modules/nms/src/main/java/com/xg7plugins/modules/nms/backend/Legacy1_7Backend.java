package com.xg7plugins.modules.nms.backend;

import com.xg7plugins.api.actor.PlatformPlayer;
import com.xg7plugins.api.utils.reflection.ReflectionClass;
import com.xg7plugins.api.utils.reflection.ReflectionMethod;
import com.xg7plugins.api.utils.reflection.ReflectionObject;
import com.xg7plugins.modules.nms.packet.NMSManagerHandle;
import com.xg7plugins.modules.nms.packet.NMSProvider;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;

/**
 * Fallback backend for Spigot 1.7.x.
 * Uses {@code ReflectionClass} / {@code ReflectionObject} so {@code Legacy17Backend}
 * never references {@code net.minecraft.util.io.netty} types at class-link time.
 */
public final class Legacy1_7Backend implements NMSProvider {

    private static final String HANDLER_NAME = "xg7-nms";
    private static final String DUPLEX_HANDLER = "net.minecraft.util.io.netty.channel.ChannelDuplexHandler";
    private static final String CHANNEL_HANDLER_CLASS = "com.xg7plugins.modules.nms.backend.Legacy17ChannelHandler";

    private NMSManagerHandle manager;
    private volatile boolean enabled;

    @Override
    public String getName() {
        return "legacy-1.7";
    }

    @Override
    public void enable(NMSManagerHandle manager) {
        this.manager = manager;
        this.enabled = true;
    }

    @Override
    public void disable() {
        this.enabled = false;
        this.manager = null;
    }

    @Override
    public void sendPacket(PlatformPlayer player, Object packet) {
        if (!enabled || player == null || packet == null) return;
        try {
            Object channel = findChannel(player.getHandle());
            if (channel == null) return;

            ReflectionObject rChannel = ReflectionObject.of(channel);
            ReflectionMethod write;
            try {
                write = rChannel.getMethod("writeAndFlush", Object.class);
            } catch (Throwable ignored) {
                write = rChannel.getMethod("write", Object.class);
            }

            Object future = write.invoke(packet);
            if (future != null) {
                ReflectionObject.of(future).getMethod("syncUninterruptibly").invoke();
            }
        } catch (Throwable ignored) {
        }
    }

    @Override
    public void sendActionBar(PlatformPlayer player, String text) {
        // Action bar packets do not exist on 1.7.
    }

    @Override
    public void sendTabList(PlatformPlayer player, String header, String footer) {
        // Tab list header/footer packets do not exist on 1.7.
    }

    void hookPlayer(PlatformPlayer player) {
        if (!enabled || player == null) return;
        try {
            Object channel = findChannel(player.getHandle());
            if (channel == null) return;

            Object pipeline = ReflectionObject.of(channel).getMethod("pipeline").invoke();
            if (pipeline == null) return;

            ReflectionObject rPipeline = ReflectionObject.of(pipeline);
            try {
                rPipeline.getMethod("remove", String.class).invoke(HANDLER_NAME);
            } catch (Throwable ignored) {
            }

            Object handler = ReflectionClass.of(CHANNEL_HANDLER_CLASS)
                    .newInstance(manager)
                    .getObject();
            if (handler == null) return;

            Class<?> duplexClass = ReflectionClass.of(DUPLEX_HANDLER).getClazz();
            rPipeline.getMethod("addFirst", String.class, duplexClass)
                    .invoke(HANDLER_NAME, handler);
        } catch (Throwable ignored) {
        }
    }

    private static Object findChannel(Object handle) {
        if (handle == null) return null;

        Object entityPlayer = handle;
        try {
            entityPlayer = ReflectionObject.of(handle).getMethod("getHandle").invoke();
        } catch (Throwable ignored) {
        }

        ReflectionObject rPlayer = ReflectionObject.of(entityPlayer);
        Object connection = firstNonNullField(rPlayer, "playerConnection", "a", "connection", "b");
        if (connection == null) return null;

        ReflectionObject rConn = ReflectionObject.of(connection);
        Object networkManager = firstNonNullField(rConn, "networkManager", "a", "manager", "network");
        if (networkManager == null) networkManager = connection;

        ReflectionObject rNet = ReflectionObject.of(networkManager);
        for (String name : new String[]{"channel", "m", "n", "k", "l"}) {
            Object value = rNet.getField(name);
            if (value != null && value.getClass().getName().contains("Channel")) return value;
        }

        for (Field field : rNet.getFields()) {
            if (Modifier.isStatic(field.getModifiers())) continue;
            try {
                field.setAccessible(true);
                Object value = field.get(networkManager);
                if (value != null && value.getClass().getName().contains("Channel")) return value;

            } catch (Throwable ignored) {
            }
        }

        return null;
    }

    private static Object firstNonNullField(ReflectionObject target, String... names) {
        for (String name : names) {
            Object value = target.getField(name);
            if (value != null) return value;
        }
        return null;
    }
}