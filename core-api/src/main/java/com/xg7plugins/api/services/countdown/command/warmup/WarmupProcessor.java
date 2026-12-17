package com.xg7plugins.api.services.countdown.command.warmup;

import com.xg7plugins.api.actor.CommandActor;
import com.xg7plugins.api.actor.PlatformPlayer;
import com.xg7plugins.api.command.processor.CommandExecutionContext;
import com.xg7plugins.api.command.processor.CommandProcessor;
import com.xg7plugins.api.plugin.Plugin;
import com.xg7plugins.api.services.countdown.CountdownService;
import com.xg7plugins.api.utils.PluginKey;
import com.xg7plugins.api.utils.time.Time;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.function.Predicate;

public class WarmupProcessor implements CommandProcessor {

    private final CountdownService countdownService;
    private final Map<PluginKey, WarmupState> pending = new ConcurrentHashMap<>();

    public WarmupProcessor(CountdownService countdownService) {
        this.countdownService = countdownService;
    }

    @Override
    public void postRun(CommandExecutionContext context, Object result) {
        if (!(result instanceof WarmupState)) {
            return;
        }

        WarmupState warmupState = (WarmupState) result;

        CommandActor actor = context.getActor();
        if (!(actor instanceof PlatformPlayer)) {
            return;
        }
        PlatformPlayer player = (PlatformPlayer) actor;

        Plugin plugin = context.getPlugin();
        String key = buildKey(player, warmupState.getId());
        PluginKey pluginKey = PluginKey.of(plugin, key);

        countdownService.cancel(plugin, "warmup:" + key);
        pending.put(pluginKey, warmupState);

        Time interval = (warmupState.getInterval() != null && !warmupState.getInterval().isExpired())
                ? warmupState.getInterval()
                : null;

        Consumer<Time> onTick = (interval != null && warmupState.getOnTick() != null)
                ? remaining -> warmupState.getOnTick().run()
                : null;

        countdownService.start(
                plugin,
                "warmup:" + key,
                warmupState.getDuration(),
                interval,
                onTick,
                () -> {
                    pending.remove(pluginKey);
                    if (warmupState.getOnFinish() != null) {
                        warmupState.getOnFinish().run();
                    }
                }
        );

        if (warmupState.getStartMessage() != null && !warmupState.getStartMessage().isEmpty()) {
            player.sendMessage(warmupState.getStartMessage());
        }
    }

    public boolean cancel(Plugin plugin, PlatformPlayer player, String warmupId) {
        String key = buildKey(player, warmupId);
        PluginKey pluginKey = PluginKey.of(plugin, key);

        WarmupState state = pending.remove(pluginKey);
        if (state == null) return false;

        countdownService.cancel(plugin, "warmup:" + key);
        if (state.getOnCancel() != null) state.getOnCancel().run();

        if (state.getCancelMessage() != null && !state.getCancelMessage().isEmpty()) player.sendMessage(state.getCancelMessage());
        return true;
    }

    public boolean hasPending(Plugin plugin, PlatformPlayer player, String warmupId) {
        return pending.containsKey(PluginKey.of(plugin, buildKey(player, warmupId)));
    }

    public void cancelAllFor(Plugin plugin, PlatformPlayer player) {
        cancelMatching(plugin, player, warmupState -> true);
    }

    public void cancelOnMove(Plugin plugin, PlatformPlayer player) {
        cancelMatching(plugin, player, WarmupState::isCancelOnMove);
    }

    public void cancelOnDamage(Plugin plugin, PlatformPlayer player) {
        cancelMatching(plugin, player, WarmupState::isCancelOnDamage);
    }

    private void cancelMatching(Plugin plugin, PlatformPlayer player, Predicate<WarmupState> filter) {
        String prefix = player.getUniqueId().toString() + ":";

        List<PluginKey> keys = new ArrayList<>();
        for (Map.Entry<PluginKey, WarmupState> entry : pending.entrySet()) {
            PluginKey pluginKey = entry.getKey();
            if (pluginKey.isSamePlugin(plugin)
                    && pluginKey.getKey().startsWith(prefix)
                    && filter.test(entry.getValue())) {
                keys.add(pluginKey);
            }
        }

        for (PluginKey pluginKey : keys) {
            String warmupId = pluginKey.getKey().substring(prefix.length());
            cancel(plugin, player, warmupId);
        }
    }

    private String buildKey(PlatformPlayer player, String warmupId) {
        return player.getUniqueId().toString() + ":" + warmupId;
    }

}
