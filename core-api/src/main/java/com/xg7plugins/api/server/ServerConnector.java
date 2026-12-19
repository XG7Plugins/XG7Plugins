package com.xg7plugins.api.server;

import com.xg7plugins.api.actor.PlatformPlayer;

public interface ServerConnector {

    boolean isAvailable();

    boolean connect(PlatformPlayer player, String serverName);

    default boolean connect(PlatformPlayer player, ServerInfo serverInfo) {
        return serverInfo != null && connect(player, serverInfo.getName());
    }

}
