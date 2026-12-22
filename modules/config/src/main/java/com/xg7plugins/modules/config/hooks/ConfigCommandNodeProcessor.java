package com.xg7plugins.modules.config.hooks;

import com.xg7plugins.api.command.node.CommandNode;
import com.xg7plugins.api.command.node.CommandNodeProcessor;
import com.xg7plugins.api.plugin.Plugin;
import com.xg7plugins.modules.config.ConfigManager;
import com.xg7plugins.modules.config.file.ConfigFile;
import com.xg7plugins.modules.config.file.ConfigSection;

public class ConfigCommandNodeProcessor implements CommandNodeProcessor {

    @Override
    public boolean process(Plugin plugin, CommandNode node) {
        ConfigManager manager = ConfigManager.of(plugin);
        ConfigFile file = plugin.isCore()
                ? manager.getConfig("core/core-commands")
                : manager.getConfig("commands");

        if (file == null) return false;

        ConfigSection section = file.section(node.getCommandPath());
        if (!section.exists()) return false;
        if (!section.get("enabled", true)) return false;

        section.getOptional("permission", String.class).ifPresent(node::setPermission);
        section.getOptional("description", String.class).ifPresent(node::setDescription);
        section.getList("aliases", String.class).ifPresent(aliases -> {
            node.addAliases(aliases);
            if (node.getParent() != null) {
                aliases.forEach(a -> node.getParent().registerChildAlias(a, node));
            }
        });
        return true;
    }


}
