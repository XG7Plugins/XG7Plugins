package com.xg7plugins.api.command.impl;

import com.xg7plugins.api.actor.CommandActor;
import com.xg7plugins.api.actor.OfflinePlatformPlayer;
import com.xg7plugins.api.actor.PlatformPlayer;
import com.xg7plugins.api.command.Command;
import com.xg7plugins.api.command.CommandState;
import com.xg7plugins.api.command.annotation.CommandInfo;
import com.xg7plugins.api.command.annotation.CoreCommand;
import com.xg7plugins.api.command.annotation.Default;
import com.xg7plugins.api.command.annotation.SubcommandInfo;
import com.xg7plugins.api.command.annotation.arguments.Guloso;
import com.xg7plugins.api.command.annotation.arguments.SuggestFrom;
import com.xg7plugins.api.platform.Platform;
import com.xg7plugins.api.plugin.CorePlugin;
import com.xg7plugins.api.plugin.Plugin;
import com.xg7plugins.api.text.Text;
import com.xg7plugins.api.utils.Pair;
import com.xg7plugins.api.utils.Variables;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@CommandInfo(
        id = "variable",
        description = "Manages global and player variables",
        permission = "xg7plugins.command.variable"
)
@CoreCommand
public class VariableCommand implements Command {

    private final Plugin plugin;

    public VariableCommand() {
        this(CorePlugin.get().getHost());
    }

    public VariableCommand(Plugin plugin) {
        this.plugin = plugin;
        if (plugin != null && plugin.getCommandManager() != null) {
            plugin.getCommandManager().registerSuggestionProvider("variable_targets",
                    actor -> targetSuggestions(false));
            plugin.getCommandManager().registerSuggestionProvider("variable_clear_targets",
                    actor -> targetSuggestions(true));
        }
    }

    @Default
    public CommandState onDefault(CommandActor actor) {
        return listVariables(actor);
    }

    @SubcommandInfo(
            value = "set <target> <name> <value>",
            description = "Sets a variable for a player or globally",
            permission = "xg7plugins.command.variable.set"
    )
    public CommandState set(CommandActor actor,
                            @SuggestFrom("variable_targets") String target,
                            String name,
                            @Guloso String value) {
        if (target.equalsIgnoreCase("global")) {
            Variables.setGlobal(name, value);
            sendMessage(actor, "&aYou set the global variable &b" + name + " &ato &b" + value + "&a.");
            return CommandState.FINE;
        }

        PlatformPlayer player = resolvePlayer(target);
        if (player == null) return playerNotFound(target);

        Variables.setPlayer(player.getUniqueId(), name, value);
        sendMessage(actor, "&aYou set the variable &b" + name + " &afor &b" + player.getName()
                + " &ato &b" + value + "&a.");
        return CommandState.FINE;
    }

    @SubcommandInfo(
            value = "delete <target> <name>",
            description = "Deletes a variable",
            permission = "xg7plugins.command.variable.delete"
    )
    public CommandState delete(CommandActor actor,
                               @SuggestFrom("variable_targets") String target,
                               String name) {
        if (target.equalsIgnoreCase("global")) {
            Variables.removeGlobal(name);
            sendMessage(actor, "&aYou removed the global variable &b" + name + "&a.");
            return CommandState.FINE;
        }

        PlatformPlayer player = resolvePlayer(target);
        if (player == null) return playerNotFound(target);

        Variables.removePlayer(player.getUniqueId(), name);
        sendMessage(actor, "&aYou removed the variable &b" + name + " &afor &b" + player.getName() + "&a.");
        return CommandState.FINE;
    }

    @SubcommandInfo(
            value = "get <target> <name>",
            description = "Gets a variable value",
            permission = "xg7plugins.command.variable.get"
    )
    public CommandState get(CommandActor actor,
                            @SuggestFrom("variable_targets") String target,
                            String name) {
        if (target.equalsIgnoreCase("global")) {
            actor.sendMessage(Text.format(Variables.getGlobal(name, "null")));
            return CommandState.FINE;
        }

        PlatformPlayer player = resolvePlayer(target);
        if (player == null) return playerNotFound(target);

        actor.sendMessage(Text.format(Variables.getPlayer(player.getUniqueId(), name, "null")));
        return CommandState.FINE;
    }

    @SubcommandInfo(
            value = "clear <target>",
            description = "Clears variables for a player, globally or for all",
            permission = "xg7plugins.command.variable.clear"
    )
    public CommandState clear(CommandActor actor, @SuggestFrom("variable_clear_targets") String target) {
        if (target.equalsIgnoreCase("all")) {
            Variables.clearGlobal();
            for (UUID uuid : Variables.getAllPlayerUUIDs()) {
                Variables.clearPlayer(uuid);
            }
            sendMessage(actor, "&aYou cleared all variables (global and players)!");
            return CommandState.FINE;
        }

        if (target.equalsIgnoreCase("global")) {
            Variables.clearGlobal();
            sendMessage(actor, "&aYou cleared all global variables!");
            return CommandState.FINE;
        }

        PlatformPlayer player = resolvePlayer(target);
        if (player == null) return playerNotFound(target);

        Variables.clearPlayer(player.getUniqueId());
        sendMessage(actor, "&aYou cleared all variables for &b" + player.getName() + "&a.");
        return CommandState.FINE;
    }

    @SubcommandInfo(
            value = "list",
            description = "Lists all global and player variables",
            permission = "xg7plugins.command.variable"
    )
    public CommandState list(CommandActor actor) {
        return listVariables(actor);
    }

    private CommandState listVariables(CommandActor actor) {
        actor.sendMessage(Text.format("&8--- &bGlobal Vars&a:"));

        List<Pair<String, String>> globalVars = Variables.getAllGlobalVariables();
        if (globalVars.isEmpty()) actor.sendMessage(Text.format("&7- none"));
        else {
            for (Pair<String, String> pair : globalVars) {
                actor.sendMessage(Text.format("&7- &d" + pair.getFirst() + " &8= &f" + pair.getSecond()));
            }
        }

        actor.sendMessage(Text.format("&8--- &eAll players vars&a:"));

        Platform platform = CorePlugin.get().getPlatform();
        List<UUID> playerIds = new ArrayList<>(Variables.getAllPlayerUUIDs());
        if (playerIds.isEmpty()) {
            actor.sendMessage(Text.format("&7- none"));
            return CommandState.FINE;
        }

        for (UUID uuid : playerIds) {
            List<Pair<String, String>> vars = Variables.getAllPlayerVariables(uuid);
            if (vars.isEmpty()) continue;

            OfflinePlatformPlayer player = platform.getOfflinePlatformPlayer(uuid);

            actor.sendMessage(Text.format("&8- &f" + player.getName() + "&a:"));
            for (Pair<String, String> pair : vars) {
                actor.sendMessage(Text.format("&7- &d" + pair.getFirst() + " &8= &f" + pair.getSecond()));
            }
        }

        return CommandState.FINE;
    }

    private PlatformPlayer resolvePlayer(String target) {
        Platform platform = CorePlugin.get().getPlatform();
        try {
            return platform.getPlayer(UUID.fromString(target));
        } catch (IllegalArgumentException ignored) {
            return platform.getPlayer(target);
        }
    }

    private List<String> targetSuggestions(boolean includeAll) {
        List<String> options = new ArrayList<>();
        options.add("global");
        if (includeAll) options.add("all");

        for (PlatformPlayer player : CorePlugin.get().getPlatform().getOnlinePlayers()) {
            options.add(player.getName());
        }
        return options;
    }

    private CommandState playerNotFound(String target) {
        return CommandState.error(plugin, "player-not-found",
                " &cPlayer &e%target% &cwas not found or is not online!", Pair.of("target", target));
    }

    private void sendMessage(CommandActor actor, String message) {
        String prefix = plugin != null ? plugin.getPrefix() : "";
        actor.sendMessage(Text.format("&8[&b" + prefix + "&8] &r" + message));
    }

}
