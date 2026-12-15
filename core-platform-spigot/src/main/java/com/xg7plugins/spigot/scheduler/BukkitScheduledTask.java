package com.xg7plugins.spigot.scheduler;

import com.xg7plugins.api.plugin.Plugin;
import com.xg7plugins.api.scheduler.ScheduledTask;
import com.xg7plugins.api.scheduler.TaskState;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;
import org.bukkit.scheduler.BukkitTask;

import java.util.UUID;
import java.util.concurrent.atomic.AtomicReference;

@Getter
@AllArgsConstructor
public class BukkitScheduledTask implements ScheduledTask {

    private final String id = UUID.randomUUID().toString();
    private final Plugin plugin;
    @Setter
    private volatile BukkitTask handle;
    private final AtomicReference<TaskState> state = new AtomicReference<>(TaskState.RUNNING);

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
