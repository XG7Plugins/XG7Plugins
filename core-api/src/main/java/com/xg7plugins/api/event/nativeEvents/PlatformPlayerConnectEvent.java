package com.xg7plugins.api.event.nativeEvents;

import com.xg7plugins.api.actor.PlatformPlayer;
import com.xg7plugins.api.event.Event;
import lombok.AllArgsConstructor;
import lombok.Getter;

@AllArgsConstructor
@Getter
public class PlatformPlayerConnectEvent implements Event {
    private final PlatformPlayer player;
}
