package com.xg7plugins.api.command;

import com.xg7plugins.api.utils.StringCases;
import com.xg7plugins.api.actor.CommandActor;
import com.xg7plugins.api.command.annotation.SubcommandInfo;
import com.xg7plugins.api.command.annotation.arguments.SuggestFrom;
import com.xg7plugins.api.plugin.CorePlugin;
import com.xg7plugins.api.plugin.Plugin;
import com.xg7plugins.api.plugin.ReloadCause;
import com.xg7plugins.api.text.Text;

public class CoreMainCommand extends MainCommand {

    private final CorePlugin corePlugin;

    public CoreMainCommand(CorePlugin plugin) {
        super(plugin.getHost());
        this.corePlugin = plugin;
    }

    @SubcommandInfo(value = "reload <plugin> [cause]")
    public CommandState onReload(CommandActor actor, Plugin plugin, @SuggestFrom("reload_causes") String rawCause) {

        if (!actor.hasPermission(StringCases.toLowerCase(corePlugin.getHost().id()) + ".command.reload") || !actor.hasPermission(StringCases.toLowerCase(plugin.id()) + ".command.reload")) {
            return CommandState.NO_PERMISSION;
        }

        ReloadCause cause = (rawCause == null || rawCause.isEmpty()) ? ReloadCause.ALL : ReloadCause.of(plugin, rawCause);

        if (cause == null) {
            return CommandState.error("unknown-reload-cause");
        }

        CorePlugin.get().reloadPlugin(plugin, cause);
        Text.send(plugin, actor, "&aPlugin &b" + plugin.id() + " &areloaded!");
        return CommandState.FINE;
    }
}
