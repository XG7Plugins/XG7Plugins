package com.xg7plugins.api.utils;

import com.xg7plugins.api.plugin.CorePlugin;
import com.xg7plugins.api.plugin.Plugin;
import lombok.Value;

import java.util.Objects;

@Value(staticConstructor = "of")
public class PluginKey {

    Plugin plugin;
    String key;

    @Override
    public boolean equals(Object obj) {
        if (this == obj) return true;
        if (!(obj instanceof PluginKey)) return false;

        PluginKey other = (PluginKey) obj;

        return this.plugin.id().equalsIgnoreCase(other.plugin.id()) && this.key.equalsIgnoreCase(other.key);
    }

    public boolean isSamePlugin(Plugin other) {
        return this.plugin.id().equals(other.id());
    }

    @Override
    public String toString() {
        return StringCases.toLowerCase(plugin.id() + ":" + key);
    }

    @Override
    public int hashCode() {
        return Objects.hash(plugin.id(), key);
    }

    public static PluginKey of(String pluginKey) {

        if (pluginKey == null) return null;

        if (!StringCases.toLowerCase(pluginKey).equals(pluginKey)) {
            throw new IllegalArgumentException(pluginKey + " is not a valid plugin key");
        }

        String[] split = pluginKey.split(":");
        if (split.length != 2) {
            throw new IllegalArgumentException(pluginKey + " is not a valid plugin key");
        }

        Plugin plugin = CorePlugin.get().getPlugin(split[0]);

        if (plugin == null) {
            throw new IllegalArgumentException(pluginKey + " is not a valid plugin in that key, the plugin doesn't exist");
        }

        String key = split[1];

        return new PluginKey(plugin, key);
    }

}
