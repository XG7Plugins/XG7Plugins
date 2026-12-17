package com.xg7plugins.api.services.cooldown.command;

import com.xg7plugins.api.command.node.CommandMethod;
import com.xg7plugins.api.command.processor.CommandExecutionContext;
import com.xg7plugins.api.command.processor.CommandProcessor;
import com.xg7plugins.api.plugin.CorePlugin;
import com.xg7plugins.api.plugin.Plugin;
import com.xg7plugins.api.services.cooldown.CooldownService;
import com.xg7plugins.api.utils.time.Time;

public class CooldownProcessor implements CommandProcessor {

    @Override
    public void postRun(CommandExecutionContext context, Object result) {
        if (context.getState().isError()) return;

        CommandMethod method = context.getCommandMethod();
        if (method == null) return;

        Cooldown cooldown = method.getMethod().getAnnotation(Cooldown.class);
        if (cooldown == null) {
            cooldown = method.getHolderClass().getAnnotation(Cooldown.class);
        }
        if (cooldown == null) return;

        CooldownService cooldownService = CorePlugin.get().getService(CooldownService.class);
        if (cooldownService == null) return;

        Plugin plugin = context.getPlugin();
        String id = cooldown.value().isEmpty() ? context.getNode().getCommandPath() : cooldown.value();
        Time duration = Time.fromString(cooldown.duration());

        cooldownService.set(plugin, context.getActor(), id, duration);
    }

}
