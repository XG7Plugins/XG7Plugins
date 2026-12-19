package com.xg7plugins.modules.config.bind;

import com.xg7plugins.api.utils.StringCases;
import com.xg7plugins.api.plugin.Plugin;
import com.xg7plugins.api.utils.PluginLogger;
import com.xg7plugins.modules.config.file.ConfigFile;
import com.xg7plugins.modules.config.file.ConfigSection;

import java.util.HashMap;
import java.util.Map;

public class DebugConfigApplier {

    public static void apply(Plugin plugin) {
        apply(plugin, ConfigFile.mainConfigOf(plugin));
    }

    public static void apply(Plugin plugin, ConfigFile config) {
        if (config == null) return;

        ConfigSection debug = config.section("debug");
        if (!debug.exists()) return;

        PluginLogger logger = plugin.getPluginLogger();
        if (logger == null) return;

        boolean enabled = debug.get("enabled", false);
        logger.setLoggingEnabled(enabled);

        Map<String, Boolean> channels = new HashMap<>();
        for (Map.Entry<String, Object> entry : debug.getData().entrySet()) {
            String key = entry.getKey();
            if ("enabled".equalsIgnoreCase(key)) continue;

            channels.put(StringCases.toLowerCase(key), Boolean.TRUE.equals(entry.getValue()));
        }

        logger.setChannelFilter(channel -> channel == null || channels.getOrDefault(StringCases.toLowerCase(channel), true));
    }
}
