package com.xg7plugins.api.command.node;

import com.xg7plugins.api.plugin.Plugin;

@FunctionalInterface
public interface CommandRegistrationHook {
    void onRegister(Plugin plugin, CommandNode node, CommandMethod method);
}
