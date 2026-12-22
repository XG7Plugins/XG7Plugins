package com.xg7plugins.modules.nms.packet;

import com.xg7plugins.api.event.EventCondition;
import com.xg7plugins.api.event.Listener;
import com.xg7plugins.api.event.handlers.RequiresPermission;
import com.xg7plugins.api.plugin.Plugin;
import com.xg7plugins.api.text.Text;
import com.xg7plugins.api.utils.reflection.ReflectionMethod;
import com.xg7plugins.api.utils.reflection.ReflectionObject;
import lombok.Getter;

import java.lang.reflect.Constructor;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CopyOnWriteArraySet;

/**
 * Packet event bus mirroring {@code com.xg7plugins.api.event.EventBus}
 * for standardized registration/dispatch of {@link PacketListener}s.
 * <p>
 * Handlers are {@code @PacketEventHandler} methods whose first parameter is
 * {@link PacketEvent} or a packet-wrapper type (e.g. PacketEvents
 * {@code WrapperPlayServerChat}). Wrappers are resolved from the event's raw
 * packet at dispatch time via a single-arg constructor — this class never
 * references PacketEvents types directly.
 * Thread-safe: packets dispatch from Netty threads.
 */
@Getter
public class PacketEventBus {

    private final Map<Plugin, Set<RegisteredPacketHandler>> registeredHandlers = new ConcurrentHashMap<>();
    private final List<RegisteredPacketHandler> handlers = new CopyOnWriteArrayList<>();
    private final Set<EventCondition> eventConditions = new CopyOnWriteArraySet<>();

    public void registerEventCondition(EventCondition eventCondition) {
        eventConditions.add(eventCondition);
    }

    public Set<RegisteredPacketHandler> getRegisteredHandlers(Plugin plugin) {
        return registeredHandlers.get(plugin);
    }

    public ArrayList<RegisteredPacketHandler> getRegisteredHandlers(Listener listener) {
        ArrayList<RegisteredPacketHandler> result = new ArrayList<>();
        for (RegisteredPacketHandler h : handlers) {
            if (h.getListener() == listener) result.add(h);
        }
        return result;
    }

    public void registerListeners(Plugin plugin, Listener... listeners) {
        for (Listener listener : listeners) {
            registerListener(plugin, listener);
        }
    }

    public void registerListener(Plugin plugin, Listener listener) {
        if (plugin == null || listener == null || !listener.shouldRegister()) return;
        if (!eventConditions.stream().allMatch(cond -> cond.shouldRegister(plugin, listener))) {
            plugin.getPluginLogger().info("events", "Skipped packet listener " + listener.getClass().getSimpleName() + " (condition/disabled).");
            return;
        }

        Set<RegisteredPacketHandler> pluginHandlers = registeredHandlers.computeIfAbsent(plugin, p -> ConcurrentHashMap.newKeySet());
        int registered = 0;
        int skipped = 0;

        for (ReflectionMethod method : ReflectionObject.of(listener).getMethods()) {
            if (!method.hasAnnotation(PacketEventHandler.class) || method.getParameterCount() < 1) continue;

            Class<?> paramType = method.getParamsTypes().get(0);
            if (paramType.isPrimitive() || paramType == void.class) {
                skipped++;
                continue;
            }

            RegisteredPacketHandler handler = new RegisteredPacketHandler(plugin, listener, method, paramType);
            handlers.add(handler);
            handlers.sort(Comparator.comparingInt(h -> h.getHandlerAnnotation().priority().ordinal()));
            pluginHandlers.add(handler);
            registered++;
        }

        plugin.getPluginLogger().info("events", "Registered packet listener " + listener.getClass().getSimpleName()
                + " (" + registered + " handlers" + (skipped > 0 ? ", " + skipped + " skipped" : "") + ")");
    }

    public void unregisterListener(Plugin plugin, Listener listener) {
        if (plugin == null || listener == null) return;
        Set<RegisteredPacketHandler> pluginHandlers = registeredHandlers.get(plugin);
        if (pluginHandlers != null) {
            pluginHandlers.removeIf(h -> h.getListener() == listener);
            if (pluginHandlers.isEmpty()) registeredHandlers.remove(plugin);
        }
        handlers.removeIf(h -> h.getListener() == listener && h.getPlugin() == plugin);
    }

    public void unregisterAllListeners(Plugin plugin) {
        if (plugin == null) return;
        if (registeredHandlers.remove(plugin) == null) return;
        handlers.removeIf(h -> h.getPlugin() == plugin);
    }

    public void invokeListenerMethod(RegisteredPacketHandler handler, PacketEvent event) {
        Set<RegisteredPacketHandler> active = registeredHandlers.get(handler.getPlugin());
        if (active == null || !active.contains(handler)) return;

        if (handler.getHandlerAnnotation().ignoreCancelled() && event.isCancelled()) return;
        if (!testRequiresPermission(handler, event)) return;

        Object arg = resolveArgument(handler, event);
        if (arg == null) return;

        try {
            handler.invoke(arg);
        } catch (Throwable t) {
            handler.getPlugin().getPluginLogger().severe(
                    "Error executing packet handler " + handler.getListener().getClass().getSimpleName()
                            + "#" + handler.getMethod().getMethod().getName(), t);
        }
    }

    public void callEvent(PacketEvent event) {
        if (event == null) return;
        for (RegisteredPacketHandler handler : handlers) {
            invokeListenerMethod(handler, event);
        }
    }

    /**
     * Resolves the method argument: {@link PacketEvent} itself, the raw packet
     * when already assignable, or a wrapper constructed from the raw packet
     * via its single-arg constructor (PacketEvents pattern).
     * Returns {@code null} when the handler does not apply to this event.
     */
    private Object resolveArgument(RegisteredPacketHandler handler, PacketEvent event) {
        Class<?> paramType = handler.getMethod().getParamsTypes().get(0);
        if (paramType == PacketEvent.class) return event;

        Object raw = event.getRawPacket();
        if (raw == null) return null;
        if (paramType.isInstance(raw)) return raw;

        try {
            for (Constructor<?> ctor : paramType.getConstructors()) {
                if (ctor.getParameterCount() == 1 && ctor.getParameterTypes()[0].isInstance(raw)) {
                    return ctor.newInstance(raw);
                }
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    private boolean testRequiresPermission(RegisteredPacketHandler handler, PacketEvent event) {
        if (!handler.hasAnnotation(RequiresPermission.class)) return true;
        String permission = handler.getAnnotation(RequiresPermission.class).value();
        if (permission == null || permission.isEmpty()) return true;
        if (event.getPlayer() == null) return true;
        if (event.getPlayer().hasPermission(permission)) return true;
        String message = handler.getAnnotation(RequiresPermission.class).messageValue();
        if (message != null && !message.isEmpty()) {
            Text.send(handler.getPlugin(), event.getPlayer(), message);
        }
        return false;
    }

    public void clear() {
        registeredHandlers.clear();
        handlers.clear();
    }
}
