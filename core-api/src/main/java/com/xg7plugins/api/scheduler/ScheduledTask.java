package com.xg7plugins.api.scheduler;

import com.xg7plugins.api.plugin.Plugin;

public interface ScheduledTask {
    String getId();
    Plugin getPlugin();
    void cancel();
    boolean isCancelled();
    TaskState getState();
}
