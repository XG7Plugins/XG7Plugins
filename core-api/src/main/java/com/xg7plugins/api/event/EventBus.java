package com.xg7plugins.api.event;

import com.xg7plugins.api.plugin.Plugin;

import java.util.*;
import java.util.stream.Collectors;

public interface EventBus {

    Map<Plugin, Set<RegisteredHandler>> getRegisteredHandlers();
    Map<Class<?>, List<RegisteredHandler>> getNativeEventHandlers();

    default void registerListeners(Plugin plugin, Listener... listeners) {
        Arrays.asList(listeners).forEach(l -> registerListener(plugin, l));
    }
    default void registerPluginListeners(Plugin plugin) {
        plugin.loadEventListeners().forEach(l -> registerListener(plugin, l));
    }

    default Set<RegisteredHandler> getRegisteredHandlers(Plugin plugin) {
        return getRegisteredHandlers().get(plugin);
    }

    default ArrayList<RegisteredHandler> getRegisteredHandlers(Listener listener) {
        return getRegisteredHandlers().values().stream()
                .flatMap(Set::stream)
                .filter(h -> h.getListener() == listener)
                .collect(Collectors.toCollection(ArrayList::new));
    }

    void registerListener(Plugin plugin, Listener listener);
    void invokeListenerMethod(RegisteredHandler handler, Object event);

    void unregisterListener(Plugin plugin, Listener listener);
    void unregisterAllListeners(Plugin plugin);

    Set<EventCondition> getEventConditions();

    void registerEventCondition(EventCondition eventCondition);

    void callEvent(Object event);
}
