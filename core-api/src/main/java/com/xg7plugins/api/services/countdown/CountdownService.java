package com.xg7plugins.api.services.countdown;

import com.xg7plugins.api.plugin.Plugin;
import com.xg7plugins.api.services.Service;
import com.xg7plugins.api.tasks.ScheduledTask;
import com.xg7plugins.api.tasks.TaskManager;
import com.xg7plugins.api.utils.PluginKey;
import com.xg7plugins.api.utils.time.Time;
import lombok.RequiredArgsConstructor;
import lombok.Setter;

import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

@RequiredArgsConstructor
public class CountdownService implements Service {

    private final TaskManager taskManager;
    private final Map<PluginKey, Countdown> activeCountdowns = new ConcurrentHashMap<>();

    @Setter
    private Time resolution = Time.of(100L);
    private ScheduledTask runnerTask;

    public void start(Plugin plugin, String id, Time duration, Runnable onFinish) {
        start(plugin, id, duration, null, null, onFinish, null);
    }

    public void start(Plugin plugin, String id, Time duration, Time interval, Consumer<Time> onTick, Runnable onFinish) {
        start(plugin, id, duration, interval, onTick, onFinish, null);
    }

    public synchronized void start(
            Plugin plugin,
            String id,
            Time duration,
            Time interval,
            Consumer<Time> onTick,
            Runnable onFinish,
            Runnable onCancel
    ) {
        if (duration == null) {
            throw new IllegalArgumentException("duration cannot be null");
        }

        Countdown countdown = new Countdown(id, duration, interval, onTick, onFinish, onCancel);
        activeCountdowns.put(PluginKey.of(plugin, id), countdown);

        if (runnerTask == null || runnerTask.isCancelled()) {
            Time tickResolution = (resolution == null || resolution.isExpired())
                    ? Time.of(100L)
                    : resolution;

            runnerTask = taskManager.scheduleAsyncRepeating(
                    plugin,
                    "countdown",
                    Time.ZERO,
                    tickResolution,
                    task -> tick()
            );
        }
    }

    public boolean cancel(Plugin plugin, String id) {
        Countdown removed = activeCountdowns.remove(PluginKey.of(plugin, id));
        if (removed == null) return false;

        removed.cancel();
        if (removed.getOnCancel() != null) {
            try {
                removed.getOnCancel().run();
            } catch (Throwable t) {
                plugin.getPluginLogger().severe("An error occurred while canceling a countdown!", t);
            }
        }
        checkStop();
        return true;
    }

    public boolean has(Plugin plugin, String id) {
        return activeCountdowns.containsKey(PluginKey.of(plugin, id));
    }

    public Time getRemaining(Plugin plugin, String id) {
        Countdown countdown = activeCountdowns.get(PluginKey.of(plugin, id));
        if (countdown == null) return Time.ZERO;
        return Time.of(countdown.getRemainingMillis(System.currentTimeMillis()));
    }

    private void tick() {
        long now = System.currentTimeMillis();
        Iterator<Map.Entry<PluginKey, Countdown>> iterator = activeCountdowns.entrySet().iterator();

        while (iterator.hasNext()) {

            Map.Entry<PluginKey, Countdown> entry = iterator.next();

            Countdown countdown = entry.getValue();

            if (countdown.isCancelled()) {
                iterator.remove();
                continue;
            }

            try {
                if (countdown.shouldTick(now)) {
                    long remaining = countdown.getRemainingMillis(now);
                    countdown.advanceTick(now);
                    countdown.getOnTick().accept(Time.of(remaining));
                }

                if (countdown.isExpired(now)) {
                    iterator.remove();
                    if (countdown.getOnFinish() != null) countdown.getOnFinish().run();
                }
            } catch (Throwable t) {
                entry.getKey().getPlugin().getPluginLogger().severe("An error occurred while processing a countdown!", t);
                iterator.remove();
            }
        }

        checkStop();
    }

    private synchronized void checkStop() {
        if (activeCountdowns.isEmpty() && runnerTask != null) {
            runnerTask.cancel();
            runnerTask = null;
        }
    }
}
