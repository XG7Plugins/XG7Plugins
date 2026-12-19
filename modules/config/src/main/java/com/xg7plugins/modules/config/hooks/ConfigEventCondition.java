package com.xg7plugins.modules.config.hooks;

import com.xg7plugins.api.event.EventCondition;
import com.xg7plugins.api.event.RegisteredHandler;
import com.xg7plugins.api.plugin.Plugin;
import com.xg7plugins.modules.config.ConfigManager;
import com.xg7plugins.modules.config.command.ConfigValueCheck;
import com.xg7plugins.modules.config.file.ConfigFile;
import lombok.Setter;

import java.util.function.BiPredicate;

@Setter
public class ConfigEventCondition implements EventCondition {

    private static BiPredicate<Plugin, Object> regionChecker = (plugin, event) -> true;

    @Override
    public boolean shouldRegisterMethod(RegisteredHandler handler) {
        ConfiguredHandler annotation = handler.getMethod().getAnnotation(ConfiguredHandler.class);
        if (annotation == null) return true;

        return checkConfigValue(handler.getPlugin(), annotation.value());
    }

    @Override
    public boolean canExecute(RegisteredHandler handler, Object event) {
        ConfiguredHandler annotation = handler.getMethod().getAnnotation(ConfiguredHandler.class);
        if (annotation == null) return true;

        Plugin plugin = handler.getPlugin();

        if (!checkConfigValue(plugin, annotation.value())) {
            return false;
        }

        return !annotation.runOnlyOnEnabledRegions() || regionChecker.test(plugin, event);
    }

    private boolean checkConfigValue(Plugin plugin, ConfigValueCheck check) {
        if (check.configName().isEmpty() || check.path().isEmpty()) {
            return true;
        }

        ConfigFile config = ConfigManager.of(plugin).getConfig(check.configName());
        if (config == null || !config.root().contains(check.path())) {
            return true;
        }

        String value = config.root().get(check.path(), String.class);
        return value != null && value.equals(check.equalsValue());
    }


}
