package com.xg7plugins.api.scheduler;

import com.xg7plugins.api.platform.Platform;
import com.xg7plugins.api.plugin.CorePlugin;
import com.xg7plugins.api.plugin.Plugin;

import java.util.function.Consumer;

public interface PlatformScheduler {

    Platform platform();

    void runSync(Plugin plugin, Runnable runnable);
    default void runSync(Runnable runnable) {
        runSync(CorePlugin.get().getHost(), runnable);
    }

    ScheduledTask scheduleSync(Plugin plugin, long delayTicks, Runnable runnable);
    default ScheduledTask scheduleSync(long delayTicks, Runnable runnable) {
        return scheduleSync(CorePlugin.get().getHost(), delayTicks, runnable);
    }

    ScheduledTask scheduleSyncRepeating(Plugin plugin, long delayTicks, long periodTicks, Consumer<ScheduledTask> task);
    default ScheduledTask scheduleSyncRepeating(long delayTicks, long periodTicks, Consumer<ScheduledTask> task) {
        return scheduleSyncRepeating(CorePlugin.get().getHost(), delayTicks, periodTicks, task);
    }
    default ScheduledTask scheduleSyncRepeating(Plugin plugin, long delayTicks, long periodTicks, Runnable runnable) {
        return scheduleSyncRepeating(plugin, delayTicks, periodTicks, t -> runnable.run());
    }
    default ScheduledTask scheduleSyncRepeating(long delayTicks, long periodTicks, Runnable runnable) {
        return scheduleSyncRepeating(CorePlugin.get().getHost(), delayTicks, periodTicks, t -> runnable.run());
    }

    default void runAt(Plugin plugin, Object locationOrEntity, Runnable runnable) {
        runSync(plugin, runnable);
    }
    default void runAt(Object locationOrEntity, Runnable runnable) {
        runAt(CorePlugin.get().getHost(), locationOrEntity, runnable);
    }

    default ScheduledTask scheduleAt(Plugin plugin, Object locationOrEntity, long delayTicks, Runnable runnable) {
        return scheduleSync(plugin, delayTicks, runnable);
    }
    default ScheduledTask scheduleAt(Object locationOrEntity, long delayTicks, Runnable runnable) {
        return scheduleAt(CorePlugin.get().getHost(), locationOrEntity, delayTicks, runnable);
    }

    default ScheduledTask scheduleAtRepeating(Plugin plugin, Object locationOrEntity, long delayTicks, long periodTicks, Consumer<ScheduledTask> task) {
        return scheduleSyncRepeating(plugin, delayTicks, periodTicks, task);
    }
    default ScheduledTask scheduleAtRepeating(Object locationOrEntity, long delayTicks, long periodTicks, Consumer<ScheduledTask> task) {
        return scheduleAtRepeating(CorePlugin.get().getHost(), locationOrEntity, delayTicks, periodTicks, task);
    }

    void runAsync(Plugin plugin, Runnable runnable);
    default void runAsync(Runnable runnable) {
        runAsync(CorePlugin.get().getHost(), runnable);
    }

    ScheduledTask scheduleAsync(Plugin plugin, long delayTicks, Runnable runnable);
    default ScheduledTask scheduleAsync(long delayTicks, Runnable runnable) {
        return scheduleAsync(CorePlugin.get().getHost(), delayTicks, runnable);
    }

    ScheduledTask scheduleAsyncRepeating(Plugin plugin, long delayTicks, long periodTicks, Consumer<ScheduledTask> task);
    default ScheduledTask scheduleAsyncRepeating(long delayTicks, long periodTicks, Consumer<ScheduledTask> task) {
        return scheduleAsyncRepeating(CorePlugin.get().getHost(), delayTicks, periodTicks, task);
    }
    default ScheduledTask scheduleAsyncRepeating(Plugin plugin, long delayTicks, long periodTicks, Runnable runnable) {
        return scheduleAsyncRepeating(plugin, delayTicks, periodTicks, t -> runnable.run());
    }
    default ScheduledTask scheduleAsyncRepeating(long delayTicks, long periodTicks, Runnable runnable) {
        return scheduleAsyncRepeating(CorePlugin.get().getHost(), delayTicks, periodTicks, t -> runnable.run());
    }

}