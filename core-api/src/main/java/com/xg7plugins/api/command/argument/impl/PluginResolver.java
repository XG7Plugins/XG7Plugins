package com.xg7plugins.api.command.argument.impl;

import com.xg7plugins.api.actor.CommandActor;
import com.xg7plugins.api.command.CommandState;
import com.xg7plugins.api.command.argument.ArgumentParseException;
import com.xg7plugins.api.command.argument.ArgumentResolver;
import com.xg7plugins.api.plugin.CorePlugin;
import com.xg7plugins.api.plugin.Plugin;

import java.util.ArrayList;
import java.util.List;

public class PluginResolver implements ArgumentResolver<Plugin> {
    @Override
    public Plugin resolve(CommandActor actor, String input) throws ArgumentParseException {
        Plugin plugin = CorePlugin.get().getPlugin(input);

        if (plugin == null) throw new ArgumentParseException(input, CommandState.error("plugin-not-found"));

        return plugin;
    }

    @Override
    public List<String> tabComplete(CommandActor actor, String input) {
        return new ArrayList<>(CorePlugin.get().getPlugins().keySet());
    }
}
