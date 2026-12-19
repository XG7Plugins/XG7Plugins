package com.xg7plugins.spigot.event;

import com.xg7plugins.api.utils.reflection.ReflectionClass;
import com.xg7plugins.api.utils.reflection.ReflectionMethod;
import com.xg7plugins.api.utils.reflection.ReflectionObject;
import org.jetbrains.annotations.NotNull;
import com.xg7plugins.api.event.*;
import com.xg7plugins.api.event.handlers.EventHandler;
import com.xg7plugins.api.event.Listener;
import com.xg7plugins.api.plugin.Plugin;
import com.xg7plugins.spigot.platform.BukkitPlatformAdapter;
import org.bukkit.Bukkit;
import org.bukkit.event.Event;
import org.bukkit.event.HandlerList;
import org.bukkit.plugin.java.JavaPlugin;

import java.lang.reflect.Method;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

public class BukkitEventBus implements EventBus {

    private final Map<Plugin, Set<RegisteredHandler>> registeredHandlers = new ConcurrentHashMap<>();
    private final Map<Class<?>, List<RegisteredHandler>> nativeEventHandlers = new ConcurrentHashMap<>();
    private final Map<Plugin, org.bukkit.event.Listener> bukkitHandlers = new ConcurrentHashMap<>();
    private final Set<EventCondition> eventConditions = new TreeSet<>(Comparator.comparing(c -> c.getClass().getName()));

    @Override
    public Map<Plugin, Set<RegisteredHandler>> getRegisteredHandlers() {
        return registeredHandlers;
    }

    @Override
    public Map<Class<?>, List<RegisteredHandler>> getNativeEventHandlers() {
        return nativeEventHandlers;
    }

    @SuppressWarnings("unchecked")
    @Override
    public void registerListener(@NotNull Plugin plugin, @NotNull Listener listener) {

        if (!listener.shouldRegister() || !eventConditions.stream().allMatch(cond -> cond.shouldRegister(plugin, listener))) {
            plugin.getPluginLogger().info("events", "Skipped listener §e" + listener.getClass().getSimpleName() + " §7(condition/disabled).");
            return;
        }

        org.bukkit.event.Listener bukkitListener = bukkitHandlers.computeIfAbsent(plugin, p -> new org.bukkit.event.Listener() {});
        Set<RegisteredHandler> handlers = registeredHandlers.computeIfAbsent(plugin, p -> new HashSet<>());

        int registeredCount = 0;
        int skippedMethods = 0;

        for (ReflectionMethod method : ReflectionObject.of(listener).getMethods()) {
            if (!method.hasAnnotation(EventHandler.class)) continue;
            if (method.getParameterCount() < 1) continue;

            RegisteredHandler handler = new RegisteredHandler(plugin, listener, method, method.getParamsTypes().get(0));

            if (!eventConditions.stream().allMatch(cond -> cond.shouldRegisterMethod(handler))) {
                skippedMethods++;
                continue;
            }

            Class<?> eventType = handler.getEventType();

            if (Event.class.isAssignableFrom(eventType)) {
                Bukkit.getPluginManager().registerEvent(
                        (Class<? extends Event>) eventType,
                        bukkitListener,
                        BukkitPlatformAdapter.toBukkit(handler.getHandlerAnnotation().priority()),
                        (ignored, event) -> invokeListenerMethod(handler, event),
                        plugin.getHandle(JavaPlugin.class),
                        handler.getHandlerAnnotation().ignoreCancelled()
                );
                handlers.add(handler);
                registeredCount++;
                continue;
            }
            if (com.xg7plugins.api.event.Event.class.isAssignableFrom(eventType)) {
                List<RegisteredHandler> list = nativeEventHandlers.computeIfAbsent(eventType, k -> new CopyOnWriteArrayList<>());
                list.add(handler);
                list.sort(Comparator.comparingInt(h -> h.getHandlerAnnotation().priority().ordinal()));
                handlers.add(handler);
                registeredCount++;
                continue;
            }

            skippedMethods++;
        }

        plugin.getPluginLogger().info("events", "Registered §b" + listener.getClass().getSimpleName()
                + " §8(§a" + registeredCount + " handlers§8"
                + (skippedMethods > 0 ? ", §e" + skippedMethods + " skipped§8" : "") + ")");
    }

    @Override
    public void invokeListenerMethod(RegisteredHandler handler, Object event) {
        Set<RegisteredHandler> active = registeredHandlers.get(handler.getPlugin());
        if (active == null || !active.contains(handler)) return;
        if (!handler.getMethod().getParamsTypes().get(0).isAssignableFrom(event.getClass())) return;

        for (EventCondition condition : eventConditions) {
            if (!condition.canExecute(handler, event)) return;
        }

        try {
            handler.invoke(event);
        } catch (Exception e) {
            handler.getPlugin().getPluginLogger().severe(
                    "Error executing §e" + handler.getListener().getClass().getSimpleName() + "#" + handler.getMethod().getMethod().getName()
                            + " §7for event §b" + event.getClass().getSimpleName(), e
            );
            throw new RuntimeException("Error invoking event method " + handler.getMethod().getMethod().getName(), e);
        }
    }

    @Override
    public void unregisterListener(Plugin plugin, Listener listener) {
        Set<RegisteredHandler> handlers = registeredHandlers.get(plugin);
        if (handlers == null) return;

        handlers.removeIf(handler -> handler.getListener().equals(listener));
    }

    @Override
    public void unregisterAllListeners(Plugin plugin) {
        registeredHandlers.remove(plugin);

        org.bukkit.event.Listener bukkitListener = bukkitHandlers.remove(plugin);
        if (bukkitListener != null) {
            HandlerList.unregisterAll(bukkitListener);
        }
    }

    @Override
    public Set<EventCondition> getEventConditions() {
        return eventConditions;
    }

    @Override
    public void registerEventCondition(EventCondition eventCondition) {
        this.eventConditions.add(eventCondition);
    }

    @Override
    public void callEvent(Object event) {
        if (event instanceof Event) {
            Bukkit.getPluginManager().callEvent((Event) event);
            return;
        }
        if (event instanceof com.xg7plugins.api.event.Event) {
            List<RegisteredHandler> handlers = nativeEventHandlers.get(event.getClass());
            if (handlers != null && !handlers.isEmpty()) {
                for (RegisteredHandler handler : handlers) invokeListenerMethod(handler, event);
            }
            return;
        }

        throw new IllegalArgumentException("Event must be either a Bukkit Event or a Core Event.");
    }
}
