package com.xg7plugins.api.services.countdown.command.confirm;

import com.xg7plugins.api.utils.time.Time;
import lombok.Value;

@Value(staticConstructor = "of")
public class ConfirmState {

    String id;
    Time time;
    String message;
    String expiredMessage;
    Runnable onConfirm;
    Runnable onCancel;

}
