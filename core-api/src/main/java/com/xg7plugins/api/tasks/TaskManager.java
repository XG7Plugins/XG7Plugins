package com.xg7plugins.api.tasks;

import com.xg7plugins.api.utils.StringCases;
import com.xg7plugins.api.plugin.CorePlugin;
import com.xg7plugins.api.plugin.Plugin;
import com.xg7plugins.api.services.countdown.CountdownService;
import com.xg7plugins.api.utils.Parser;
import com.xg7plugins.api.utils.PluginKey;
import com.xg7plugins.api.utils.reflection.ReflectionClass;
import com.xg7plugins.api.utils.reflection.ReflectionMethod;
import com.xg7plugins.api.utils.time.Time;
import com.xg7plugins.api.utils.time.TimeParser;
import lombok.Getter;
import lombok.Setter;

import java.util.Collections;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.*;
import java.util.function.Consumer;
import java.util.stream.Collectors;

@Getter
public class TaskManager {

    @Setter
    private PlatformScheduler platformScheduler;

    private final Map<String, ExecutorService> executors = new ConcurrentHashMap<>();
    private ScheduledExecutorService defaultScheduledExecutor;

    private final Map<PluginKey, ScheduledTask> activeTasks = new ConcurrentHashMap<>();
    private final Map<PluginKey, RegisteredTimerTask> timerTasks = new ConcurrentHashMap<>();

    public TaskManager(PlatformScheduler platformScheduler) {
        this.platformScheduler = platformScheduler;
        resizeDefaultPool(Math.max(1, Runtime.getRuntime().availableProcessors()));

        registerDefaultExecutors();
    }

    public void resizeDefaultPool(int corePoolSize) {
        int threads = Math.max(1, corePoolSize);
        ScheduledExecutorService old = this.defaultScheduledExecutor;
        this.defaultScheduledExecutor = Executors.newScheduledThreadPool(threads);
        if (old != null) old.shutdown();
    }

    private void registerDefaultExecutors() {
        registerExecutor("commands", Executors.newSingleThreadExecutor());
        registerExecutor("files", Executors.newCachedThreadPool());
        registerExecutor("countdown", Executors.newSingleThreadExecutor());
    }


    public void registerExecutor(String name, ExecutorService executor) {
        if (name == null || executor == null) return;
        executors.put(StringCases.toLowerCase(name), executor);
    }

    public ExecutorService getExecutor(String name) {
        if (name == null || name.trim().isEmpty()) return defaultScheduledExecutor;
        return executors.getOrDefault(StringCases.toLowerCase(name), defaultScheduledExecutor);
    }

    public void removeExecutor(String name) {
        if (name == null) return;
        ExecutorService removed = executors.remove(StringCases.toLowerCase(name));
        if (removed != null) {
            removed.shutdown();
        }
    }

    public void runSync(Plugin plugin, Runnable runnable) {
        platformScheduler.runSync(plugin, runnable);
    }

    public void runSync(Runnable runnable) {
        platformScheduler.runSync(runnable);
    }

    public ScheduledTask scheduleSync(Plugin plugin, long delayTicks, Runnable runnable) {
        return track(plugin, platformScheduler.scheduleSync(plugin, delayTicks, runnable));
    }

    public ScheduledTask scheduleSync(long delayTicks, Runnable runnable) {
        return scheduleSync(CorePlugin.get().getHost(), delayTicks, runnable);
    }

    public ScheduledTask scheduleSyncRepeating(Plugin plugin, long delayTicks, long periodTicks, Consumer<ScheduledTask> task) {
        return track(plugin, platformScheduler.scheduleSyncRepeating(plugin, delayTicks, periodTicks, task));
    }

    public ScheduledTask scheduleSyncRepeating(long delayTicks, long periodTicks, Consumer<ScheduledTask> task) {
        return scheduleSyncRepeating(CorePlugin.get().getHost(), delayTicks, periodTicks, task);
    }

    public ScheduledTask scheduleSyncRepeating(Plugin plugin, long delayTicks, long periodTicks, Runnable runnable) {
        return scheduleSyncRepeating(plugin, delayTicks, periodTicks, t -> runnable.run());
    }

    public void runAt(Plugin plugin, Object locationOrEntity, Runnable runnable) {
        platformScheduler.runAt(plugin, locationOrEntity, runnable);
    }

    public ScheduledTask scheduleAt(Plugin plugin, Object locationOrEntity, long delayTicks, Runnable runnable) {
        return track(plugin, platformScheduler.scheduleAt(plugin, locationOrEntity, delayTicks, runnable));
    }

    public ScheduledTask scheduleAtRepeating(Plugin plugin, Object locationOrEntity, long delayTicks, long periodTicks, Consumer<ScheduledTask> task) {
        return track(plugin, platformScheduler.scheduleAtRepeating(plugin, locationOrEntity, delayTicks, periodTicks, task));
    }

    public void runAsync(String executorName, Runnable runnable) {
        ExecutorService pool = getExecutor(executorName);
        pool.submit(() -> {
            try {
                runnable.run();
            } catch (Throwable t) {
                CorePlugin.get().getPluginLogger().severe("Task failed to execute!", t);
            }
        });
    }

    public void runAsync(Plugin plugin, Runnable runnable) {
        platformScheduler.runAsync(plugin, runnable);
    }

    public void runAsync(Runnable runnable) {
        runAsync((String) null, runnable);
    }

    public ScheduledTask scheduleAsync(Plugin plugin, String executorName, Time delay, Runnable runnable) {
        ExecutorService targetPool = getExecutor(executorName);
        PoolScheduledTask handle = new PoolScheduledTask(plugin);
        long delayMs = Math.max(0L, delay.toMilliseconds());

        ScheduledFuture<?> future = defaultScheduledExecutor.schedule(() -> {
            if (handle.isCancelled()) return;
            targetPool.submit(() -> {
                try {
                    if (!handle.isCancelled()) runnable.run();
                } catch (Throwable t) {
                    plugin.getPluginLogger().severe("Task failed to execute!", t);
                } finally {
                    handle.markCompleted();
                }
            });
        }, delayMs, TimeUnit.MILLISECONDS);

        handle.setFuture(future);
        return track(plugin, handle);
    }

    public ScheduledTask scheduleAsync(Plugin plugin, Time delay, Runnable runnable) {
        return scheduleAsync(plugin, null, delay, runnable);
    }

    public ScheduledTask scheduleAsyncRepeating(Plugin plugin, String executorName, Time delay, Time period, Consumer<ScheduledTask> task) {
        ExecutorService targetPool = getExecutor(executorName);
        PoolScheduledTask handle = new PoolScheduledTask(plugin);
        long delayMs = Math.max(0L, delay.toMilliseconds());
        long periodMs = Math.max(1L, period.toMilliseconds());

        ScheduledFuture<?> future = defaultScheduledExecutor.scheduleWithFixedDelay(() -> {
            if (handle.isCancelled()) return;
            targetPool.submit(() -> {
                try {
                    if (!handle.isCancelled()) task.accept(handle);
                } catch (Throwable t) {
                    plugin.getPluginLogger().severe("Task failed to execute!", t);
                }
            });
        }, delayMs, periodMs, TimeUnit.MILLISECONDS);

        handle.setFuture(future);
        return track(plugin, handle);
    }

    public ScheduledTask scheduleAsyncRepeating(Plugin plugin, Time delay, Time period, Consumer<ScheduledTask> task) {
        return scheduleAsyncRepeating(plugin, null, delay, period, task);
    }

    public void runAsyncNative(Plugin plugin, Runnable runnable) {
        platformScheduler.runAsync(plugin, runnable);
    }

    public void runAsyncNative(Runnable runnable) {
        runAsyncNative(CorePlugin.get().getHost(), runnable);
    }

    public ScheduledTask scheduleAsyncNative(Plugin plugin, long delayTicks, Runnable runnable) {
        return track(plugin, platformScheduler.scheduleAsync(plugin, delayTicks, runnable));
    }

    public ScheduledTask scheduleAsyncNative(long delayTicks, Runnable runnable) {
        return scheduleAsyncNative(CorePlugin.get().getHost(), delayTicks, runnable);
    }

    public ScheduledTask scheduleAsyncRepeatingNative(Plugin plugin, long delayTicks, long periodTicks, Consumer<ScheduledTask> task) {
        return track(plugin, platformScheduler.scheduleAsyncRepeating(plugin, delayTicks, periodTicks, task));
    }

    public ScheduledTask scheduleAsyncRepeatingNative(long delayTicks, long periodTicks, Consumer<ScheduledTask> task) {
        return scheduleAsyncRepeatingNative(CorePlugin.get().getHost(), delayTicks, periodTicks, task);
    }

    public ScheduledTask scheduleAsyncRepeatingNative(Plugin plugin, long delayTicks, long periodTicks, Runnable runnable) {
        return scheduleAsyncRepeatingNative(plugin, delayTicks, periodTicks, t -> runnable.run());
    }

    public ScheduledTask scheduleAsyncRepeatingNative(long delayTicks, long periodTicks, Runnable runnable) {
        return scheduleAsyncRepeatingNative(CorePlugin.get().getHost(), delayTicks, periodTicks, t -> runnable.run());
    }


    public void registerTimerTasks(Plugin plugin, Object... holders) {
        for (Object holder : holders) {
            if (holder == null) continue;

            ReflectionClass rClass = ReflectionClass.of(holder.getClass());

            if (rClass.hasAnnotation(Scheduled.class) && holder instanceof Runnable) {
                Scheduled meta = rClass.getAnnotation(Scheduled.class);
                registerTimerDefinition(plugin, meta, (Runnable) holder);
            }

            for (ReflectionMethod method : rClass.getMethods()) {
                if (method.hasAnnotation(Scheduled.class)) {
                    Scheduled meta = method.getAnnotation(Scheduled.class);
                    ReflectionMethod bound = new ReflectionMethod(holder, method.getMethod());
                    registerTimerDefinition(plugin, meta, bound::invoke);
                }
            }
        }
    }

    private void registerTimerDefinition(Plugin plugin, Scheduled meta, Runnable action) {
        RegisteredTimerTask entry = new RegisteredTimerTask(plugin, meta, action);
        timerTasks.put(PluginKey.of(plugin, meta.id()), entry);

        if (meta.autoStart()) startTimerTask(plugin, meta.id());

    }

    public void startTimerTask(PluginKey key) {
        if (key == null) return;
        Plugin plugin = key.getPlugin();

        RegisteredTimerTask entry = timerTasks.get(key);
        if (entry == null || entry.isRunning()) return;

        Scheduled meta = entry.meta;
        String executorName = meta.executor().trim();

        if (!executorName.isEmpty() || !meta.isNative()) {
            entry.handle = scheduleAsyncRepeating(
                    plugin,
                    executorName,
                    TimeParser.convertToTime(meta.delay()),
                    TimeParser.convertToTime(meta.period()),
                    t -> entry.action.run()
            );
            return;
        }

        if (!meta.async()) {
            entry.handle = scheduleSyncRepeating(
                    plugin,
                    Parser.LONG.convert(meta.delay()),
                    Parser.LONG.convert(meta.period()),
                    t -> entry.action.run()
            );
            return;
        }

        entry.handle = scheduleAsyncRepeatingNative(
                plugin,
                Parser.LONG.convert(meta.delay()),
                Parser.LONG.convert(meta.period()),
                t -> entry.action.run()
        );
    }


    public void startTimerTask(Plugin plugin, String id) {
        startTimerTask(PluginKey.of(plugin, id));
    }

    public void startTimerTask(String pluginKey) {
        startTimerTask(PluginKey.of(pluginKey));
    }

    public void cancelTimerTask(PluginKey key) {
        RegisteredTimerTask entry = key == null ? null : timerTasks.get(key);
        if (entry != null && entry.handle != null) {
            entry.handle.cancel();
            entry.handle = null;
        }
    }

    public void cancelTimerTask(Plugin plugin, String id) {
        cancelTimerTask(PluginKey.of(plugin, id));
    }

    public void cancelTimerTask(String pluginKey) {
        cancelTimerTask(PluginKey.of(pluginKey));
    }

    public void deleteTimerTask(PluginKey key) {
        if (key == null) return;
        RegisteredTimerTask entry = timerTasks.remove(key);
        if (entry != null && entry.handle != null) {
            entry.handle.cancel();
            entry.handle = null;
        }
    }

    public void deleteTimerTask(Plugin plugin, String id) {
        deleteTimerTask(PluginKey.of(plugin, id));
    }

    public void deleteTimerTask(String pluginKey) {
        deleteTimerTask(PluginKey.of(pluginKey));
    }

    public RegisteredTimerTask getTimerTask(PluginKey key) {
        return key == null ? null : timerTasks.get(key);
    }

    public RegisteredTimerTask getTimerTask(Plugin plugin, String id) {
        return getTimerTask(PluginKey.of(plugin, id));
    }

    public RegisteredTimerTask getTimerTask(String pluginKey) {
        return getTimerTask(PluginKey.of(pluginKey));
    }

    public boolean containsTimerTask(PluginKey key) {
        return key != null && timerTasks.containsKey(key);
    }

    public void reloadTimerTasks(Plugin plugin) {
        timerTasks.forEach((key, entry) -> {
            if (!key.isSamePlugin(plugin)) return;
            if (entry.handle != null) {
                entry.handle.cancel();
                entry.handle = null;
            }
            if (entry.meta.autoStart()) {
                startTimerTask(plugin, entry.meta.id());
            }
        });
    }

    public void cancelAll(Plugin plugin) {
        if (plugin == null) return;

        timerTasks.forEach((key, entry) -> {
            if (key.isSamePlugin(plugin) && entry.handle != null) {
                entry.handle.cancel();
                entry.handle = null;
            }
        });

        activeTasks.entrySet().removeIf(entry -> {
            if (entry.getKey().isSamePlugin(plugin)) {
                entry.getValue().cancel();
                return true;
            }
            return false;
        });
    }

    public void shutdown() {
        timerTasks.values().forEach(entry -> {
            if (entry.handle != null) entry.handle.cancel();
        });
        timerTasks.clear();

        activeTasks.values().forEach(ScheduledTask::cancel);
        activeTasks.clear();

        defaultScheduledExecutor.shutdown();
        executors.values().forEach(ExecutorService::shutdown);
        executors.clear();
    }

    private ScheduledTask track(Plugin plugin, ScheduledTask task) {
        if (plugin != null && task != null) {
            activeTasks.put(PluginKey.of(plugin, task.getId()), task);
        }
        return task;
    }

    public Set<ScheduledTask> getScheduledTasks(Plugin plugin) {
        if (plugin == null) return Collections.emptySet();
        return activeTasks.entrySet().stream()
                .filter((e) -> e.getKey().isSamePlugin(plugin))
                .map(Map.Entry::getValue)
                .collect(Collectors.toSet());
    }

    @Getter
    public static class RegisteredTimerTask {
        private final Plugin plugin;
        private final Scheduled meta;
        private final Runnable action;
        private ScheduledTask handle;

        RegisteredTimerTask(Plugin plugin, Scheduled meta, Runnable action) {
            this.plugin = plugin;
            this.meta = meta;
            this.action = action;
        }

        public String getId() {
            return meta.id();
        }

        public boolean isRunning() {
            return handle != null && !handle.isCancelled() && handle.getState() == TaskState.RUNNING;
        }

        public TaskState getTaskState() {
            return isRunning() ? TaskState.RUNNING : TaskState.IDLE;
        }
    }

}
