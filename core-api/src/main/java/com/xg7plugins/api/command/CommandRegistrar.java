package com.xg7plugins.api.command;

import com.xg7plugins.api.command.node.CommandNode;
import com.xg7plugins.api.plugin.Plugin;

public interface CommandRegistrar {

    void register(Plugin plugin, CommandNode root);

    void unregister(Plugin plugin, CommandNode root);

    void unregisterAll(Plugin plugin);

}
