package com.xg7plugins.api.command;

import com.xg7plugins.api.actor.CommandActor;
import com.xg7plugins.api.command.annotation.*;
import com.xg7plugins.api.command.annotation.arguments.Guloso;
import com.xg7plugins.api.command.annotation.arguments.SuggestFrom;
import com.xg7plugins.api.command.help.HelpSender;
import com.xg7plugins.api.command.node.CommandNode;
import com.xg7plugins.api.plugin.CorePlugin;
import com.xg7plugins.api.plugin.Plugin;
import com.xg7plugins.api.plugin.ReloadCause;
import lombok.RequiredArgsConstructor;

@RequiredArgsConstructor
public class MainCommand implements Command {

    protected final Plugin plugin;

    @Default
    public CommandState onDefault(CommandActor actor) {
        return onHelp(actor, "");
    }

    @SubcommandInfo("help [query]")
    public CommandState onHelp(CommandActor actor, @Guloso String query) {
        HelpSender helpSender = plugin.getCommandManager().getHelpSender();
        if (helpSender == null) {
            return CommandState.FINE;
        }

        CommandNode rootNode = plugin.getCommandManager().getRootCommands().get(plugin.description().mainCommandName().toLowerCase());
        return helpSender.sendHelp(actor, rootNode, query);
    }

    @SubcommandInfo(value = "reload [cause]")
    public CommandState onReload(CommandActor actor, @SuggestFrom("reload_causes") String rawCause) {
        if (!actor.hasPermission(CorePlugin.get().getHost().name().toLowerCase() + ".command.reload") || !actor.hasPermission(plugin.name().toLowerCase() + ".command.reload")) {
            return CommandState.NO_PERMISSION;
        }

        ReloadCause cause = (rawCause == null || rawCause.isEmpty()) ? ReloadCause.ALL : ReloadCause.of(plugin, rawCause);

        if (cause == null) {
            return CommandState.error("unknown-reload-cause");
        }

        CorePlugin.get().reloadPlugin(plugin, cause);
        return CommandState.FINE;
    }
}