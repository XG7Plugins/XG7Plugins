package com.xg7plugins.modules.nms.packet;

import com.xg7plugins.api.actor.PlatformPlayer;

/**
 * Callback surface exposed to backends so they can dispatch packet events
 * without depending on {@code NMSManager} concrete type in their signatures
 * beyond this interface (keeps classloading isolated).
 */
public interface NMSManagerHandle {

    /**
     * Dispatches an inbound packet to registered listeners.
     *
     * @return {@code false} if any listener cancelled the event (packet should be dropped)
     */
    boolean dispatchReceive(PlatformPlayer player, String packetId, Object rawPacket);

    /**
     * Dispatches an outbound packet to registered listeners.
     *
     * @return {@code false} if any listener cancelled the event (packet should be dropped)
     */
    boolean dispatchSend(PlatformPlayer player, String packetId, Object rawPacket);

}
