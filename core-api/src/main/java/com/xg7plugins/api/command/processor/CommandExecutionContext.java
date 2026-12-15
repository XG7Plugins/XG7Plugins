package com.xg7plugins.api.command.processor;

import com.xg7plugins.api.actor.CommandActor;
import com.xg7plugins.api.command.CommandState;
import com.xg7plugins.api.command.node.CommandMethod;
import com.xg7plugins.api.command.node.CommandNode;
import com.xg7plugins.api.plugin.Plugin;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class CommandExecutionContext {

    private final Plugin plugin;
    private final CommandActor actor;
    private final String label;
    private final String[] args;

    private CommandNode node;
    private CommandMethod commandMethod;
    private CommandState state = CommandState.FINE;
    private boolean auditForced;
    private boolean async;

    public CommandExecutionContext(Plugin plugin, CommandActor actor, CommandNode node, String label, String[] args) {
        this.plugin = plugin;
        this.actor = actor;
        this.node = node;
        this.label = label;
        this.args = args;
    }

    public String getCommand() {
        if (args == null || args.length == 0) return label;
        return label + " " + String.join(" ", args);
    }
}
