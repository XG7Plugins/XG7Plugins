package com.xg7plugins.api.services.countdown;

import com.xg7plugins.api.utils.time.Time;
import lombok.Getter;

import java.util.function.Consumer;

@Getter
public class Countdown {

    private final String id;
    private final long endTimeMillis;
    private final long intervalMillis;
    private long nextTickMillis;

    private final Consumer<Time> onTick;
    private final Runnable onFinish;
    private final Runnable onCancel;

    private volatile boolean cancelled;

    public Countdown(
            String id,
            Time duration,
            Time interval,
            Consumer<Time> onTick,
            Runnable onFinish,
            Runnable onCancel
    ) {
        long now = System.currentTimeMillis();
        this.id = id;
        this.endTimeMillis = now + duration.toMilliseconds();
        this.intervalMillis = (interval == null) ? Long.MAX_VALUE : Math.max(1L, interval.toMilliseconds());
        this.nextTickMillis = now;
        this.onTick = onTick;
        this.onFinish = onFinish;
        this.onCancel = onCancel;
    }

    public long getRemainingMillis(long now) {
        return Math.max(0L, endTimeMillis - now);
    }

    public boolean isExpired(long now) {
        return now >= endTimeMillis;
    }

    public boolean shouldTick(long now) {
        return onTick != null && now >= nextTickMillis;
    }

    public void advanceTick(long now) {
        this.nextTickMillis = (intervalMillis == Long.MAX_VALUE)
                ? Long.MAX_VALUE
                : now + intervalMillis;
    }

    public void cancel() {
        this.cancelled = true;
    }
}