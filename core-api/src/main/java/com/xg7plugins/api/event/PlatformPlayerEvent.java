package com.xg7plugins.api.event;

import com.xg7plugins.api.actor.PlatformPlayer;

public interface PlatformPlayerEvent extends Event {

    PlatformPlayer getPlayer();

}
