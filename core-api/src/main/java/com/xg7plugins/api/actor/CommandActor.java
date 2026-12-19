package com.xg7plugins.api.actor;

import com.xg7plugins.api.plugin.CorePlugin;
import com.xg7plugins.api.text.Text;

public interface CommandActor {

    String getName();
    boolean hasPermission(String permission);
    boolean isOp();

    void sendMessage(Text text);
    default void sendMessage(String text) {
        Text.send(CorePlugin.get().getHost(), this, text);
    }

    <T> T getHandle();

    default boolean isPlayer() {
        return this instanceof PlatformPlayer;
    }

    default PlatformPlayer asPlayer() {
        return (PlatformPlayer) this;
    }

}
