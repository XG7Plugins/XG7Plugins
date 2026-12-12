package com.xg7plugins.api.command;

import com.xg7plugins.api.command.node.CommandNode;
import com.xg7plugins.api.plugin.Plugin;

import java.util.Collections;
import java.util.List;

@FunctionalInterface
public interface CommandAliasProvider {
    List<String> provide(Plugin plugin, CommandNode node);

    static CommandAliasProvider defaultProvider() {
        return (plugin, node) -> Collections.emptyList();
    }
}
