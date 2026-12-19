package com.xg7plugins.modules.lang.listener;

import com.xg7plugins.api.event.Listener;
import com.xg7plugins.api.event.handlers.EventHandler;
import com.xg7plugins.api.event.nativeEvents.PlatformPlayerConnectEvent;
import com.xg7plugins.api.event.nativeEvents.PlatformPlayerQuitEvent;
import com.xg7plugins.api.plugin.CorePlugin;
import com.xg7plugins.modules.lang.LangModule;

public class LangPlayerListener implements Listener {

    @EventHandler
    public void onConnect(PlatformPlayerConnectEvent event) {
        if (!CorePlugin.isInitialized()) return;
        CorePlugin.get().getModule(LangModule.class)
                .ifPresent(module -> module.getManager().handlePlayerJoin(event.getPlayer()));
    }

    @EventHandler
    public void onQuit(PlatformPlayerQuitEvent event) {
        if (!CorePlugin.isInitialized()) return;
        CorePlugin.get().getModule(LangModule.class)
                .ifPresent(module -> module.getManager().handlePlayerQuit(event.getPlayer()));
    }
}
