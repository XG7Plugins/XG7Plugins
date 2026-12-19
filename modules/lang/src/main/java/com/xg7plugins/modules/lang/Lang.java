package com.xg7plugins.modules.lang;

import com.xg7plugins.api.plugin.Plugin;
import com.xg7plugins.modules.config.file.ConfigFile;
import com.xg7plugins.modules.config.file.ConfigSection;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.Collections;
import java.util.List;

@Getter
@AllArgsConstructor
public class Lang {

    private final Plugin plugin;
    private final ConfigFile langConfigFile;
    private final String langId;

    public boolean has(String path) {
        if (path == null || path.isEmpty() || langConfigFile == null) return false;
        return langConfigFile.root().contains(path);
    }

    public String get(String path) {
        String fallback = fallback(path);

        if (path == null || path.isEmpty() || langConfigFile == null) return fallback;

        ConfigSection root = langConfigFile.root();
        if (!root.contains(path)) return fallback;

        Object value = root.get(path);
        if (value == null) return fallback;
        return String.valueOf(value);
    }

    public List<String> getList(String path) {
        if (path == null || path.isEmpty() || langConfigFile == null) return Collections.emptyList();
        return langConfigFile.root().getList(path, String.class).orElse(Collections.emptyList());
    }

    public ConfigSection getLangConfiguration() {
        return langConfigFile == null ? null : langConfigFile.root();
    }

    private String fallback(String path) {
        String pluginId = plugin == null ? "unknown" : plugin.id();
        return path + " not found on lang: " + langId + " in plugin " + pluginId;
    }
}
