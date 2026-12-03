package com.xg7plugins.api.event;

import com.xg7plugins.api.plugin.Plugin;

public interface EventCondition {

    default boolean shouldRegister(Plugin plugin, Listener listener) {
        return true;
    }

    default boolean shouldRegisterMethod(RegisteredHandler handler) {
        return true;
    }

    default boolean canExecute(RegisteredHandler handler, Object event) {
        return true;
    }

}
