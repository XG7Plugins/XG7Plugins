package com.xg7plugins.folia.scheduler;

import com.xg7plugins.api.plugin.Plugin;
import com.xg7plugins.api.scheduler.ScheduledTask;
import com.xg7plugins.api.scheduler.TaskState;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

public class FoliaScheduledTask implements ScheduledTask {

    private final String id = UUID.randomUUID().toString();
    private final Plugin plugin;
    private volatile io.papermc.paper.threadedregions.scheduler.ScheduledTask handle;
    private final AtomicReference<TaskState> state = new AtomicReference<>(TaskState.RUNNING);

    public FoliaScheduledTask(Plugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public String getId() {
        return id;
    }

    @Override
    public Plugin getPlugin() {
        return plugin;
    }

    void setHandle(io.papermc.paper.threadedregions.scheduler.ScheduledTask handle) {
        if (handle == null) {
            state.set(TaskState.CANCELLED);
            return;
        }
        this.handle = handle;
    }

    void markCompleted() {
        state.compareAndSet(TaskState.RUNNING, TaskState.IDLE);
    }

    @Override
    public void cancel() {
        state.set(TaskState.CANCELLED);
        if (handle != null) handle.cancel();
    }

    @Override
    public boolean isCancelled() {
        return state.get() == TaskState.CANCELLED || (handle != null && handle.isCancelled());
    }

    @Override
    public TaskState getState() {
        if (isCancelled()) return TaskState.CANCELLED;
        return state.get();
    }
}
