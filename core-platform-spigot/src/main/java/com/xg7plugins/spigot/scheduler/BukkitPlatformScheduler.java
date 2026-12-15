package com.xg7plugins.spigot.scheduler;

import com.xg7plugins.api.platform.Platform;
import com.xg7plugins.api.plugin.Plugin;
import com.xg7plugins.api.scheduler.PlatformScheduler;
import com.xg7plugins.api.scheduler.ScheduledTask;
import org.bukkit.Bukkit;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.function.Consumer;

public class BukkitPlatformScheduler implements PlatformScheduler {

    private final Platform platform;

    public BukkitPlatformScheduler(Platform platform) {
        this.platform = platform;
    }

    @Override
    public Platform platform() {
        return platform;
    }

    @Override
    public void runSync(Plugin plugin, Runnable runnable) {
        Bukkit.getScheduler().runTask(plugin.getHandle(JavaPlugin.class), runnable);
    }

    @Override
    public ScheduledTask scheduleSync(Plugin plugin, long delayTicks, Runnable runnable) {
        BukkitScheduledTask wrapper = new BukkitScheduledTask(plugin, null);
        org.bukkit.scheduler.BukkitTask task = Bukkit.getScheduler().runTaskLater(plugin.getHandle(JavaPlugin.class), () -> {
            if (wrapper.isCancelled()) return;
            try {
                runnable.run();
            } finally {
                wrapper.markCompleted();
            }
        }, Math.max(0L, delayTicks));
        wrapper.setHandle(task);
        return wrapper;
    }

    @Override
    public ScheduledTask scheduleSyncRepeating(Plugin plugin, long delayTicks, long periodTicks, Consumer<ScheduledTask> task) {
        BukkitScheduledTask wrapper = new BukkitScheduledTask(plugin, null);
        org.bukkit.scheduler.BukkitTask bukkitTask = Bukkit.getScheduler().runTaskTimer(plugin.getHandle(JavaPlugin.class), () -> {
            if (wrapper.isCancelled()) return;
            task.accept(wrapper);
        }, Math.max(0L, delayTicks), Math.max(1L, periodTicks));
        wrapper.setHandle(bukkitTask);
        return wrapper;
    }

    @Override
    public void runAsync(Plugin plugin, Runnable runnable) {
        Bukkit.getScheduler().runTaskAsynchronously(plugin.getHandle(JavaPlugin.class), runnable);
    }

    @Override
    public ScheduledTask scheduleAsync(Plugin plugin, long delayTicks, Runnable runnable) {
        BukkitScheduledTask wrapper = new BukkitScheduledTask(plugin, null);
        org.bukkit.scheduler.BukkitTask task = Bukkit.getScheduler().runTaskLaterAsynchronously(plugin.getHandle(JavaPlugin.class), () -> {
            if (wrapper.isCancelled()) return;
            try {
                runnable.run();
            } finally {
                wrapper.markCompleted();
            }
        }, Math.max(0L, delayTicks));
        wrapper.setHandle(task);
        return wrapper;
    }

    @Override
    public ScheduledTask scheduleAsyncRepeating(Plugin plugin, long delayTicks, long periodTicks, Consumer<ScheduledTask> task) {
        BukkitScheduledTask wrapper = new BukkitScheduledTask(plugin, null);
        org.bukkit.scheduler.BukkitTask bukkitTask = Bukkit.getScheduler().runTaskTimerAsynchronously(plugin.getHandle(JavaPlugin.class), () -> {
            if (wrapper.isCancelled()) return;
            task.accept(wrapper);
        }, Math.max(0L, delayTicks), Math.max(1L, periodTicks));
        wrapper.setHandle(bukkitTask);
        return wrapper;
    }
}
