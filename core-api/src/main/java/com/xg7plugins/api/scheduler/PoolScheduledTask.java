package com.xg7plugins.api.scheduler;

import com.xg7plugins.api.plugin.Plugin;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;

import java.util.UUID;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicReference;

@Getter
@RequiredArgsConstructor
public class PoolScheduledTask implements ScheduledTask {

    @Setter
    private String id = UUID.randomUUID().toString();
    private final Plugin plugin;
    private final AtomicReference<TaskState> state = new AtomicReference<>(TaskState.RUNNING);
    private volatile Future<?> future;

    void setFuture(Future<?> future) {
        this.future = future;
    }

    void markCompleted() {
        state.compareAndSet(TaskState.RUNNING, TaskState.IDLE);
    }

    @Override
    public void cancel() {
        state.set(TaskState.CANCELLED);
        if (future != null) future.cancel(false);
    }

    @Override
    public boolean isCancelled() {
        return state.get() == TaskState.CANCELLED || (future != null && future.isCancelled());
    }

    @Override
    public TaskState getState() {
        if (isCancelled()) return TaskState.CANCELLED;
        return state.get();
    }

}
