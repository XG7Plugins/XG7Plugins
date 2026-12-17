package com.xg7plugins.api.services.countdown.command.warmup;

import com.xg7plugins.api.utils.time.Time;
import lombok.Value;

@Value(staticConstructor = "of")
public class WarmupState {

    String id;
    Time duration;
    Time interval;
    String startMessage;
    String cancelMessage;
    boolean cancelOnMove;
    boolean cancelOnDamage;
    Runnable onTick;
    Runnable onFinish;
    Runnable onCancel;

    public static WarmupState of(String id, Time duration, Runnable onFinish) {
        return of(id, duration, Time.ZERO, null, null, true, true, null, onFinish, null);
    }

    public static WarmupState of(String id, Time duration, Time interval, Runnable onTick, Runnable onFinish) {
        return of(id, duration, interval, null, null, true, true, onTick, onFinish, null);
    }

}
