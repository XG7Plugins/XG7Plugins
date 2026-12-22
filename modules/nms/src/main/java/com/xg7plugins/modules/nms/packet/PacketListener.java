package com.xg7plugins.modules.nms.packet;

import com.xg7plugins.api.event.Listener;

/**
 * Marker for packet listeners. Methods annotated with {@link PacketEventHandler}
 * whose first parameter is {@link PacketEvent} or a packet-wrapper type
 * (e.g. PacketEvents {@code WrapperPlayServerChat}) are discovered by
 * {@link PacketEventBus}. Filter direction inside the handler via
 * {@link PacketEvent#getDirection()}.
 */
public interface PacketListener extends Listener {
}
