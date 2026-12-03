package com.xg7plugins.api.actor;

import com.xg7plugins.api.text.Text;

public interface CommandActor {

    String getName();
    boolean hasPermission(String permission);
    void sendMessage(Text text);

    <T> T getHandle();

    default boolean isPlayer() {
        return this instanceof PlatformPlayer;
    }

    default PlatformPlayer asPlayer() {
        return (PlatformPlayer) this;
    }

}
