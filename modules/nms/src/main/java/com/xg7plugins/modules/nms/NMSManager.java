package com.xg7plugins.modules.nms;

import com.xg7plugins.api.actor.PlatformPlayer;
import com.xg7plugins.api.plugin.CorePlugin;
import com.xg7plugins.api.plugin.Plugin;
import com.xg7plugins.api.server.MinecraftVersion;
import com.xg7plugins.api.utils.PluginLogger;
import com.xg7plugins.api.utils.reflection.ReflectionClass;
import com.xg7plugins.modules.nms.packet.NMSManagerHandle;
import com.xg7plugins.modules.nms.packet.NMSProvider;
import com.xg7plugins.modules.nms.packet.PacketDirection;
import com.xg7plugins.modules.nms.packet.PacketEvent;
import com.xg7plugins.modules.nms.packet.PacketEventBus;
import com.xg7plugins.modules.nms.packet.PacketListener;
import com.xg7plugins.modules.nms.packet.RegisteredPacketHandler;
import lombok.Getter;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;

/**
 * Coordinates the active packet backend and dispatches packet events through
 * {@link PacketEventBus}. Packets run on Netty threads; the bus owns all
 * thread-safe listener state.
 * <p>
 * Backend concrete types are never referenced in fields or signatures —
 * they are loaded via {@code Class.forName} only when their dependencies exist
 * (same isolation pattern as {@code CacheManager}/{@code RedisBackend}).
 */
@Getter
public class NMSManager implements NMSManagerHandle {

    private static final String PKT_EVENTS_BACKEND = "com.xg7plugins.modules.nms.backend.PacketEventsBackend";
    private static final String LEGACY_17_BACKEND = "com.xg7plugins.modules.nms.backend.Legacy17Backend";

    private final PacketEventBus packetEventBus = new PacketEventBus();

    private volatile NMSProvider backend;
    private volatile boolean enabled;

    /**
     * Selects and enables the best backend for the current server.
     *
     * @return the active backend name, or {@code null} if none could be loaded
     */
    public String enable() {
        if (enabled) return backend != null ? backend.getName() : null;

        PluginLogger logger = CorePlugin.get().getPluginLogger();

        this.backend = selectBackend();
        if (backend == null) {
            logger.warn("nms", "No NMS/packet backend available on this server.");
            return null;
        }

        try {
            backend.enable(this);
            this.enabled = true;
            logger.info("nms", "NMS backend enabled: " + backend.getName());
            return backend.getName();
        } catch (Throwable t) {
            logger.severe("Failed to enable NMS backend '" + backend.getName() + "': " + t.getMessage());
            this.enabled = false;
            return null;
        }
    }

    public void disable() {
        NMSProvider current = backend;
        if (current != null) {
            try {
                current.disable();
            } catch (Throwable ignored) {
            }
        }
        backend = null;
        enabled = false;
        packetEventBus.clear();
    }

    public void reload() {
        String previous = backend != null ? backend.getName() : null;
        disable();
        String next = enable();
        CorePlugin.get().getPluginLogger().info("nms", "NMS reloaded (backend: " + previous + " -> " + next + ")");
    }

    private NMSProvider selectBackend() {
        boolean packetEventsPresent = ReflectionClass.exists("com.github.retrooper.packetevents.PacketEvents");
        boolean isLegacy17 = ReflectionClass.exists("net.minecraft.util.io.netty.channel.ChannelDuplexHandler");

        MinecraftVersion version = CorePlugin.get().getPlatform().getMinecraftVersion();
        isLegacy17 = isLegacy17 || version.isOlderThan(MinecraftVersion.PROTOCOL_1_8_8);

        String backend = isLegacy17 ? LEGACY_17_BACKEND : packetEventsPresent ? PKT_EVENTS_BACKEND : null;

        if (backend == null) return null;
        try {
            return (NMSProvider) ReflectionClass.of(backend).newInstance().getObject();
        } catch (Throwable t) {
            CorePlugin.get().getPluginLogger().severe("Backend " + backend + " not loadable: " + t);
        }
        return null;
    }

    @Override
    public boolean dispatchReceive(PlatformPlayer player, String packetId, Object rawPacket) {
        return dispatch(player, packetId, rawPacket, PacketDirection.RECEIVE);
    }

    @Override
    public boolean dispatchSend(PlatformPlayer player, String packetId, Object rawPacket) {
        return dispatch(player, packetId, rawPacket, PacketDirection.SEND);
    }

    private boolean dispatch(PlatformPlayer player, String packetId, Object rawPacket, PacketDirection direction) {
        if (!enabled) return true;

        PacketEvent event = new PacketEvent(player, packetId, rawPacket, direction);
        packetEventBus.callEvent(event);
        return !event.isCancelled();
    }

    public void sendPacket(PlatformPlayer player, Object packet) {
        NMSProvider current = backend;
        if (current == null || player == null || packet == null) return;
        try {
            current.sendPacket(player, packet);
        } catch (Throwable t) {
            CorePlugin.get().getPluginLogger().warn("nms", "sendPacket failed: " + t.getMessage());
        }
    }

    public void sendActionBar(PlatformPlayer player, String text) {
        NMSProvider current = backend;
        if (current == null || player == null) return;
        try {
            current.sendActionBar(player, text);
        } catch (Throwable t) {
            CorePlugin.get().getPluginLogger().warn("nms", "sendActionBar failed: " + t.getMessage());
        }
    }

    public void sendTitle(PlatformPlayer player, String title, String subtitle,
                          int fadeIn, int stay, int fadeOut) {
        NMSProvider current = backend;
        if (current == null || player == null) return;
        try {
            current.sendTitle(player, title, subtitle, fadeIn, stay, fadeOut);
        } catch (Throwable t) {
            CorePlugin.get().getPluginLogger().warn("nms", "sendTitle failed: " + t.getMessage());
        }
    }

    public void sendTabList(PlatformPlayer player, String header, String footer) {
        NMSProvider current = backend;
        if (current == null || player == null) return;
        try {
            current.sendTabList(player, header, footer);
        } catch (Throwable t) {
            CorePlugin.get().getPluginLogger().warn("nms", "sendTabList failed: " + t.getMessage());
        }
    }

    public boolean hasBackend() {
        return enabled && backend != null;
    }

    public List<PacketListener> getListenersOf(Plugin plugin) {
        Set<RegisteredPacketHandler> handlers = packetEventBus.getRegisteredHandlers(plugin);
        if (handlers == null) return Collections.emptyList();
        List<PacketListener> result = new ArrayList<>();
        for (RegisteredPacketHandler handler : handlers) {
            if (handler.getListener() instanceof PacketListener && !result.contains(handler.getListener())) {
                result.add((PacketListener) handler.getListener());
            }
        }
        return result;
    }


}
