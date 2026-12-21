package com.xg7plugins.api.event.nativeEvents;

import com.xg7plugins.api.event.Event;
import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.UUID;

@Getter
public class PlatformPlayerPreLoginEvent implements Event {
    private final UUID uniqueId;
    private final String name;
    private boolean allowed = true;
    private String disallowReason;

    public PlatformPlayerPreLoginEvent(UUID uniqueId, String name) {
        this.uniqueId = uniqueId;
        this.name = name;
    }

    public void allow() {
        this.allowed = true;
        this.disallowReason = null;
    }

    public void disallow(String reason) {
        this.allowed = false;
        this.disallowReason = reason;
    }
}
