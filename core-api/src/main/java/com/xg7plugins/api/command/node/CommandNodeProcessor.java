package com.xg7plugins.api.command.node;

import com.xg7plugins.api.plugin.Plugin;

@FunctionalInterface
public interface CommandNodeProcessor {
    boolean process(Plugin plugin, CommandNode node);
}
