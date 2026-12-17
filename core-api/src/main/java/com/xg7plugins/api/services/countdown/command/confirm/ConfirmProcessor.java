package com.xg7plugins.api.services.countdown.command.confirm;

import com.xg7plugins.api.actor.CommandActor;
import com.xg7plugins.api.actor.PlatformPlayer;
import com.xg7plugins.api.command.processor.CommandExecutionContext;
import com.xg7plugins.api.command.processor.CommandProcessor;
import com.xg7plugins.api.plugin.Plugin;
import com.xg7plugins.api.services.countdown.CountdownService;
import com.xg7plugins.api.utils.PluginKey;
import com.xg7plugins.api.utils.time.Time;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class ConfirmProcessor implements CommandProcessor {

    private final CountdownService countdownService;
    private final Map<PluginKey, ConfirmState> pending = new ConcurrentHashMap<>();

    public ConfirmProcessor(CountdownService countdownService) {
        this.countdownService = countdownService;
    }

    @Override
    public void postRun(CommandExecutionContext context, Object result) {
        if (!(result instanceof ConfirmState)) {
            return;
        }

        ConfirmState confirmState = (ConfirmState) result;

        CommandActor actor = context.getActor();
        Plugin plugin = context.getPlugin();
        String key = buildKey(actor, confirmState.getId());
        PluginKey pluginKey = PluginKey.of(plugin, key);

        countdownService.cancel(plugin, "confirm:" + key);
        pending.put(pluginKey, confirmState);

        countdownService.start(
                plugin,
                "confirm:" + key,
                confirmState.getTime(),
                null,
                null,
                () -> {
                    pending.remove(pluginKey);
                    if (confirmState.getExpiredMessage() != null && !confirmState.getExpiredMessage().isEmpty()) {
                        actor.sendMessage(confirmState.getExpiredMessage());
                    }
                },
                null
        );

        if (confirmState.getMessage() != null && !confirmState.getMessage().isEmpty()) {
            actor.sendMessage(confirmState.getMessage());
        }
    }

    public boolean confirm(Plugin plugin, CommandActor actor, String confirmId) {
        String key = buildKey(actor, confirmId);
        PluginKey pluginKey = PluginKey.of(plugin, key);

        ConfirmState state = pending.remove(pluginKey);
        if (state == null) return false;

        countdownService.cancel(plugin, "confirm:" + key);
        if (state.getOnConfirm() != null) state.getOnConfirm().run();
        return true;
    }

    public boolean cancel(Plugin plugin, CommandActor actor, String confirmId) {
        String key = buildKey(actor, confirmId);
        PluginKey pluginKey = PluginKey.of(plugin, key);

        ConfirmState state = pending.remove(pluginKey);
        if (state == null) return false;

        countdownService.cancel(plugin, "confirm:" + key);
        if (state.getOnCancel() != null) {
            state.getOnCancel().run();
        }
        return true;
    }

    private String buildKey(CommandActor actor, String confirmId) {
        String actorId = (actor instanceof PlatformPlayer)
                ? ((PlatformPlayer) actor).getUniqueId().toString()
                : "CONSOLE";
        return actorId + ":" + confirmId;
    }
}