package com.xg7plugins.modules.nms.packet;

import com.xg7plugins.api.actor.PlatformPlayer;
import com.xg7plugins.api.event.PlatformPlayerEvent;
import lombok.Data;

/**
 * Packet pipeline event. Handlers registered on {@link PacketEventBus}
 * receive this type or a packet-wrapper type (constructed from
 * {@link #getRawPacket()}) via {@code @PacketEventHandler}; filter direction
 * with {@link #getDirection()} when a method cares about only one side.
 */
@Data
public class PacketEvent implements PlatformPlayerEvent {
    private final PlatformPlayer player;
    private final String packetId;
    private final Object rawPacket;
    private final PacketDirection direction;
    private boolean cancelled;
}
