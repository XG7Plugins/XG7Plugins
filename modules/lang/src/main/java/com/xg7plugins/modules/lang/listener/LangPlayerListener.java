package com.xg7plugins.modules.lang.listener;

import com.xg7plugins.api.actor.PlatformPlayer;
import com.xg7plugins.api.event.EventPriority;
import com.xg7plugins.api.event.Listener;
import com.xg7plugins.api.event.handlers.EventHandler;
import com.xg7plugins.api.event.nativeEvents.PlatformPlayerConnectEvent;
import com.xg7plugins.api.event.nativeEvents.PlatformPlayerPreLoginEvent;
import com.xg7plugins.api.event.nativeEvents.PlatformPlayerQuitEvent;
import com.xg7plugins.api.module.ModuleNotFoundException;
import com.xg7plugins.api.plugin.CorePlugin;
import com.xg7plugins.modules.database.DatabaseManager;
import com.xg7plugins.modules.database.DatabaseModule;
import com.xg7plugins.modules.lang.LangManager;
import com.xg7plugins.modules.lang.LangModule;
import com.xg7plugins.modules.lang.player.LangData;
import com.xg7plugins.modules.lang.player.LangDataRepository;

public class LangPlayerListener implements Listener {

    @EventHandler
    public void onConnect(PlatformPlayerPreLoginEvent event) {
        if (!CorePlugin.isInitialized()) return;

        DatabaseManager manager = DatabaseModule.get().getManager();

        try {
            LangDataRepository repository = manager.getRepositoryManager().getRepository(LangDataRepository.class);
            LangData loaded = repository.get(event.getUniqueId());
            if (loaded == null) repository.add(new LangData(event.getUniqueId(), null));
            event.allow();
        } catch (Exception e) {
            event.disallow(e.getMessage());
            throw new RuntimeException(e);
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onJoin(PlatformPlayerConnectEvent event) {
        LangModule.manager().handlePlayerJoin(event.getPlayer());
    }

    @EventHandler
    public void onQuit(PlatformPlayerQuitEvent event) {
        if (!CorePlugin.isInitialized()) return;
        LangModule.manager().handlePlayerQuit(event.getPlayer());
    }
}
