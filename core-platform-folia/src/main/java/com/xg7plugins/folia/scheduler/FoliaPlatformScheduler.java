package com.xg7plugins.folia.scheduler;

import com.xg7plugins.api.platform.Platform;
import com.xg7plugins.api.plugin.Plugin;
import com.xg7plugins.api.scheduler.PlatformScheduler;
import com.xg7plugins.api.scheduler.ScheduledTask;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Entity;

import java.util.concurrent.TimeUnit;
import java.util.function.Consumer;

public record FoliaPlatformScheduler(Platform platform) implements PlatformScheduler {

    private static final long MS_PER_TICK = 50L;

    private static org.bukkit.plugin.Plugin bukkitHandle(Plugin plugin) {
        return plugin.getHandle(org.bukkit.plugin.Plugin.class);
    }

    @Override
    public void runSync(Plugin plugin, Runnable runnable) {
        Bukkit.getGlobalRegionScheduler().run(bukkitHandle(plugin), t -> runnable.run());
    }

    @Override
    public ScheduledTask scheduleSync(Plugin plugin, long delayTicks, Runnable runnable) {
        FoliaScheduledTask wrapper = new FoliaScheduledTask(plugin);
        io.papermc.paper.threadedregions.scheduler.ScheduledTask handle =
                Bukkit.getGlobalRegionScheduler().runDelayed(bukkitHandle(plugin), t -> {
                    if (wrapper.isCancelled()) return;
                    try {
                        runnable.run();
                    } finally {
                        wrapper.markCompleted();
                    }
                }, Math.max(1L, delayTicks));
        wrapper.setHandle(handle);
        return wrapper;
    }

    @Override
    public ScheduledTask scheduleSyncRepeating(Plugin plugin, long delayTicks, long periodTicks, Consumer<ScheduledTask> task) {
        FoliaScheduledTask wrapper = new FoliaScheduledTask(plugin);
        io.papermc.paper.threadedregions.scheduler.ScheduledTask handle =
                Bukkit.getGlobalRegionScheduler().runAtFixedRate(bukkitHandle(plugin), t -> {
                    if (wrapper.isCancelled()) return;
                    task.accept(wrapper);
                }, Math.max(1L, delayTicks), Math.max(1L, periodTicks));
        wrapper.setHandle(handle);
        return wrapper;
    }


    @Override
    public void runAsync(Plugin plugin, Runnable runnable) {
        Bukkit.getAsyncScheduler().runNow(bukkitHandle(plugin), t -> runnable.run());
    }

    @Override
    public ScheduledTask scheduleAsync(Plugin plugin, long delayTicks, Runnable runnable) {
        FoliaScheduledTask wrapper = new FoliaScheduledTask(plugin);
        io.papermc.paper.threadedregions.scheduler.ScheduledTask handle =
                Bukkit.getAsyncScheduler().runDelayed(bukkitHandle(plugin), t -> {
                    if (wrapper.isCancelled()) return;
                    try {
                        runnable.run();
                    } finally {
                        wrapper.markCompleted();
                    }
                }, Math.max(0L, delayTicks) * MS_PER_TICK, TimeUnit.MILLISECONDS);
        wrapper.setHandle(handle);
        return wrapper;
    }

    @Override
    public ScheduledTask scheduleAsyncRepeating(Plugin plugin, long delayTicks, long periodTicks, Consumer<ScheduledTask> task) {
        FoliaScheduledTask wrapper = new FoliaScheduledTask(plugin);
        io.papermc.paper.threadedregions.scheduler.ScheduledTask handle =
                Bukkit.getAsyncScheduler().runAtFixedRate(bukkitHandle(plugin), t -> {
                    if (wrapper.isCancelled()) return;
                    task.accept(wrapper);
                }, Math.max(1L, delayTicks) * MS_PER_TICK, Math.max(1L, periodTicks) * MS_PER_TICK, TimeUnit.MILLISECONDS);
        wrapper.setHandle(handle);
        return wrapper;
    }

    @Override
    public void runAt(Plugin plugin, Object locationOrEntity, Runnable runnable) {
        org.bukkit.plugin.Plugin bp = bukkitHandle(plugin);

        if (locationOrEntity instanceof Entity) {
            ((Entity) locationOrEntity).getScheduler().run(bp, t -> runnable.run(), null);
            return;
        }
        if (locationOrEntity instanceof Location) {
            Bukkit.getRegionScheduler().run(bp, (Location) locationOrEntity, t -> runnable.run());
            return;
        }
        runSync(plugin, runnable);
    }

    @Override
    public ScheduledTask scheduleAt(Plugin plugin, Object locationOrEntity, long delayTicks, Runnable runnable) {
        org.bukkit.plugin.Plugin bp = bukkitHandle(plugin);

        if (locationOrEntity instanceof Entity) {
            FoliaScheduledTask wrapper = new FoliaScheduledTask(plugin);
            io.papermc.paper.threadedregions.scheduler.ScheduledTask handle =
                    ((Entity) locationOrEntity).getScheduler().runDelayed(bp, t -> {
                        if (wrapper.isCancelled()) return;
                        try {
                            runnable.run();
                        } finally {
                            wrapper.markCompleted();
                        }
                    }, null, Math.max(1L, delayTicks));
            wrapper.setHandle(handle);
            return wrapper;
        }
        if (locationOrEntity instanceof Location) {
            FoliaScheduledTask wrapper = new FoliaScheduledTask(plugin);
            io.papermc.paper.threadedregions.scheduler.ScheduledTask handle =
                    Bukkit.getRegionScheduler().runDelayed(bp, (Location) locationOrEntity, t -> {
                        if (wrapper.isCancelled()) return;
                        try {
                            runnable.run();
                        } finally {
                            wrapper.markCompleted();
                        }
                    }, Math.max(1L, delayTicks));
            wrapper.setHandle(handle);
            return wrapper;
        }
        return scheduleSync(plugin, delayTicks, runnable);
    }

    @Override
    public ScheduledTask scheduleAtRepeating(Plugin plugin, Object locationOrEntity, long delayTicks, long periodTicks, Consumer<ScheduledTask> task) {
        org.bukkit.plugin.Plugin bp = bukkitHandle(plugin);

        if (locationOrEntity instanceof Entity) {
            FoliaScheduledTask wrapper = new FoliaScheduledTask(plugin);
            io.papermc.paper.threadedregions.scheduler.ScheduledTask handle =
                    ((Entity) locationOrEntity).getScheduler().runAtFixedRate(bp, t -> {
                        if (wrapper.isCancelled()) return;
                        task.accept(wrapper);
                    }, null, Math.max(1L, delayTicks), Math.max(1L, periodTicks));
            wrapper.setHandle(handle);
            return wrapper;
        }
        if (locationOrEntity instanceof Location) {
            FoliaScheduledTask wrapper = new FoliaScheduledTask(plugin);
            io.papermc.paper.threadedregions.scheduler.ScheduledTask handle =
                    Bukkit.getRegionScheduler().runAtFixedRate(bp, (Location) locationOrEntity, t -> {
                        if (wrapper.isCancelled()) return;
                        task.accept(wrapper);
                    }, Math.max(0L, delayTicks), Math.max(1L, periodTicks));
            wrapper.setHandle(handle);
            return wrapper;
        }
        return scheduleSyncRepeating(plugin, delayTicks, periodTicks, task);
    }
}
