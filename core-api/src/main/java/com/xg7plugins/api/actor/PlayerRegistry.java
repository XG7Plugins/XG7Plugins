package com.xg7plugins.api.actor;

import com.xg7plugins.api.event.nativeEvents.PlatformPlayerConnectEvent;
import com.xg7plugins.api.event.nativeEvents.PlatformPlayerQuitEvent;
import com.xg7plugins.api.platform.Platform;
import lombok.RequiredArgsConstructor;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@RequiredArgsConstructor
public abstract class PlayerRegistry<H> {

    private final Map<UUID, PlatformPlayer> players = new ConcurrentHashMap<>();

    private final Platform platform;

    public PlatformPlayer get(UUID id) { return players.get(id); }
    public Collection<PlatformPlayer> online() { return players.values(); }

    protected abstract UUID uuidOf(H handle);
    protected abstract PlatformPlayer wrap(H handle);

    public void loadOnlinePlayers(Collection<? extends H> onlinePlayers) {
        onlinePlayers.forEach(this::handleJoin);
    }

    public void handleJoin(H handle) {
        UUID id = uuidOf(handle);
        if (players.containsKey(id)) return;
        PlatformPlayer player = wrap(handle);
        if (players.putIfAbsent(id, player) != null) return;
        platform.getEventBus().callEvent(new PlatformPlayerConnectEvent(player));
    }

    public void handleQuit(H handle) {
        PlatformPlayer player = players.get(uuidOf(handle));
        if (player == null) return;
        players.remove(uuidOf(handle));
        platform.getEventBus().callEvent(new PlatformPlayerQuitEvent(player));
    }

    public void clear() {
        players.clear();
    }
}
