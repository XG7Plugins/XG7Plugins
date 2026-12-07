package com.xg7plugins.api.command.node;

import com.xg7plugins.api.plugin.Plugin;

@FunctionalInterface
public interface CommandNodeProcessor {
    void process(Plugin plugin, CommandNode node);
}
