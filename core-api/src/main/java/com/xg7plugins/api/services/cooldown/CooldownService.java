package com.xg7plugins.api.services.cooldown;

import com.xg7plugins.api.actor.CommandActor;
import com.xg7plugins.api.actor.PlatformPlayer;
import com.xg7plugins.api.plugin.Plugin;
import com.xg7plugins.api.services.Service;
import com.xg7plugins.api.utils.PluginKey;
import com.xg7plugins.api.utils.time.Time;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class CooldownService implements Service {

    public static final String CONSOLE_ID = "CONSOLE";
    private final Map<PluginKey, Time> cooldowns = new ConcurrentHashMap<>();

    public void set(Plugin plugin, String key, Time duration) {
        if (plugin == null || key == null || duration == null) {
            throw new IllegalArgumentException("plugin, key and duration cannot be null");
        }
        cooldowns.put(PluginKey.of(plugin, key), Time.now().add(duration));
    }

    public void set(Plugin plugin, CommandActor actor, String id, Time duration) {
        set(plugin, actorKey(actor, id), duration);
    }

    public boolean isOnCooldown(Plugin plugin, String key) {
        return !getRemaining(plugin, key).isExpired();
    }

    public boolean isOnCooldown(Plugin plugin, CommandActor actor, String id) {
        return isOnCooldown(plugin, actorKey(actor, id));
    }

    public Time getRemaining(Plugin plugin, String key) {
        PluginKey pluginKey = PluginKey.of(plugin, key);
        Time expiresAt = cooldowns.get(pluginKey);
        if (expiresAt == null) return Time.ZERO;

        long remaining = expiresAt.toMilliseconds() - System.currentTimeMillis();
        if (remaining <= 0L) {
            cooldowns.remove(pluginKey, expiresAt);
            return Time.ZERO;
        }
        return Time.of(remaining);
    }

    public Time getRemaining(Plugin plugin, CommandActor actor, String id) {
        return getRemaining(plugin, actorKey(actor, id));
    }

    public void remove(Plugin plugin, String key) {
        cooldowns.remove(PluginKey.of(plugin, key));
    }

    public void remove(Plugin plugin, CommandActor actor, String id) {
        remove(plugin, actorKey(actor, id));
    }

    public void clearFor(Plugin plugin) {
        cooldowns.keySet().removeIf(k -> k.isSamePlugin(plugin));
    }

    public void clearFor(Plugin plugin, CommandActor actor) {
        String prefix = actorId(actor) + ":";
        cooldowns.keySet().removeIf(k -> k.isSamePlugin(plugin) && k.getKey().startsWith(prefix));
    }

    public int cleanup() {
        long now = System.currentTimeMillis();
        int removed = 0;

        for (Map.Entry<PluginKey, Time> entry : cooldowns.entrySet()) {
            Time expiresAt = entry.getValue();
            if (expiresAt != null && expiresAt.toMilliseconds() <= now && cooldowns.remove(entry.getKey(), expiresAt)) {
                removed++;
            }
        }
        return removed;
    }

    private String actorKey(CommandActor actor, String id) {
        return actorId(actor) + ":" + id;
    }

    private String actorId(CommandActor actor) {
        if (actor == null) throw new IllegalArgumentException("actor cannot be null");
        return (actor instanceof PlatformPlayer)
                ? ((PlatformPlayer) actor).getUniqueId().toString()
                : CONSOLE_ID;
    }
}