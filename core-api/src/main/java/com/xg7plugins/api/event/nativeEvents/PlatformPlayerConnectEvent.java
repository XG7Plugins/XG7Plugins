package com.xg7plugins.api.event.nativeEvents;

import com.xg7plugins.api.actor.PlatformPlayer;
import com.xg7plugins.api.event.PlatformPlayerEvent;
import lombok.AllArgsConstructor;
import lombok.Getter;

@AllArgsConstructor
@Getter
public class PlatformPlayerConnectEvent implements PlatformPlayerEvent {
    private final PlatformPlayer player;
}
