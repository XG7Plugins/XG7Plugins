package com.xg7plugins.modules.nms.packet;

import com.xg7plugins.api.actor.PlatformPlayer;

/**
 * SPI for NMS/packet backends. Implementations must not leak backend-specific
 * types (PacketEvents, net.minecraft, io.netty) into this interface.
 * Concrete backends are loaded via {@code Class.forName} only when their
 * dependencies are present on the server.
 */
public interface NMSProvider {

    String getName();

    void enable(NMSManagerHandle manager);

    void disable();

    void sendPacket(PlatformPlayer player, Object packet);

    void sendActionBar(PlatformPlayer player, String text);

    void sendTabList(PlatformPlayer player, String header, String footer);

}
