package com.xg7plugins.api.services.cooldown.command;

import com.xg7plugins.api.actor.CommandActor;
import com.xg7plugins.api.command.CommandState;
import com.xg7plugins.api.command.condition.CommandExecutionCondition;
import com.xg7plugins.api.command.node.CommandMethod;
import com.xg7plugins.api.command.node.CommandNode;
import com.xg7plugins.api.plugin.CorePlugin;
import com.xg7plugins.api.services.cooldown.CooldownService;
import com.xg7plugins.api.plugin.Plugin;
import com.xg7plugins.api.utils.Pair;
import com.xg7plugins.api.utils.time.Time;
import lombok.AllArgsConstructor;

@AllArgsConstructor
public class CooldownCondition implements CommandExecutionCondition {

    @Override
    public CommandState test(CommandActor actor, CommandNode node, CommandMethod method) {
        if (method == null) return CommandState.FINE;

        Cooldown cooldown = method.getMethod().getAnnotation(Cooldown.class);
        if (cooldown == null) {
            cooldown = method.getHolderClass().getAnnotation(Cooldown.class);
        }
        if (cooldown == null) return CommandState.FINE;

        CooldownService cooldownService = CorePlugin.get().getService(CooldownService.class);
        if (cooldownService == null) return CommandState.FINE;

        Plugin plugin = node.getPlugin();
        String id = cooldown.value().isEmpty() ? node.getCommandPath() : cooldown.value();

        if (cooldownService.isOnCooldown(plugin, actor, id)) {
            Time remaining = cooldownService.getRemaining(plugin, actor, id);
            return CommandState.error(cooldown.message(), Pair.of("time", remaining.toString()));
        }

        return CommandState.FINE;
    }

}
