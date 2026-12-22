package com.xg7plugins.modules.nms.backend;

import com.github.retrooper.packetevents.PacketEvents;
import com.github.retrooper.packetevents.event.PacketListenerAbstract;
import com.github.retrooper.packetevents.event.PacketReceiveEvent;
import com.github.retrooper.packetevents.event.PacketSendEvent;
import com.github.retrooper.packetevents.manager.player.PlayerManager;
import com.github.retrooper.packetevents.manager.server.ServerVersion;
import com.github.retrooper.packetevents.protocol.chat.ChatTypes;
import com.github.retrooper.packetevents.wrapper.PacketWrapper;
import com.github.retrooper.packetevents.wrapper.play.server.*;
import com.xg7plugins.api.actor.PlatformPlayer;
import com.xg7plugins.api.plugin.CorePlugin;
import com.xg7plugins.modules.nms.packet.NMSManagerHandle;
import com.xg7plugins.modules.nms.packet.NMSProvider;
import io.github.retrooper.packetevents.adventure.serializer.legacy.LegacyComponentSerializer;
import net.kyori.adventure.text.Component;
import org.jetbrains.annotations.NotNull;

import java.util.UUID;

/**
 * PacketEvents backend for Spigot/Paper/Folia 1.8+, Fabric and modern Forge/NeoForge.
 * Only classloaded when {@code com.github.retrooper.packetevents.PacketEvents} is present
 * (checked via {@code Class.forName} in {@code NMSManager} before instantiation).
 */
public final class PacketEventsBackend implements NMSProvider {

    private NMSManagerHandle manager;
    private PacketListenerAbstract peListener;

    @Override
    public String getName() {
        return "packetevents";
    }

    @Override
    public void enable(NMSManagerHandle manager) {
        this.manager = manager;

        this.peListener = new PacketListenerAbstract() {
            @Override
            public void onPacketReceive(@NotNull PacketReceiveEvent event) {
                dispatch(event, false);
            }

            @Override
            public void onPacketSend(@NotNull PacketSendEvent event) {
                dispatch(event, true);
            }

            private void dispatch(com.github.retrooper.packetevents.event.ProtocolPacketEvent event, boolean send) {
                NMSManagerHandle m = PacketEventsBackend.this.manager;
                if (m == null) return;

                PlatformPlayer player = CorePlugin.get().getPlatform().getPlayer(event.getUser().getUUID());
                String packetId = event.getPacketType().getName();

                boolean allow = send
                        ? m.dispatchSend(player, packetId, event)
                        : m.dispatchReceive(player, packetId, event);

                if (!allow) event.setCancelled(true);

            }
        };

        PacketEvents.getAPI().getEventManager().registerListener(peListener);
    }

    @Override
    public void disable() {
        if (peListener != null) {
            try {
                PacketEvents.getAPI().getEventManager().unregisterListener(peListener);
            } catch (Throwable ignored) {
            }
            peListener = null;
        }
        manager = null;
    }

    @Override
    public void sendPacket(PlatformPlayer player, Object packet) {
        if (player == null || packet == null) return;
        Object handle = player.getHandle();
        if (handle == null) return;

        if (packet instanceof PacketWrapper) PacketEvents.getAPI().getPlayerManager().sendPacket(handle, (PacketWrapper<?>) packet);
        else PacketEvents.getAPI().getPlayerManager().sendPacket(handle, packet);
    }

    @Override
    public void sendActionBar(PlatformPlayer player, String text) {
        if (player == null || text == null) return;
        Object handle = player.getHandle();
        if (handle == null) return;

        Component component = LegacyComponentSerializer.legacySection().deserialize(text);
        ServerVersion version = PacketEvents.getAPI().getServerManager().getVersion();

        PacketWrapper<?> packet = version.isNewerThanOrEquals(ServerVersion.V_1_17)
                ? new WrapperPlayServerActionBar(component)
                : new WrapperPlayServerChatMessage(new com.github.retrooper.packetevents.protocol.chat.message.ChatMessage_v1_16(component, ChatTypes.GAME_INFO, new UUID(0L, 0L)));

        PacketEvents.getAPI().getPlayerManager().sendPacket(handle, packet);
    }

    @Override
    public void sendTabList(PlatformPlayer player, String header, String footer) {
        if (player == null) return;
        try {
            Object handle = player.getHandle();
            if (handle == null) return;

            WrapperPlayServerPlayerListHeaderAndFooter wrapper =
                    new WrapperPlayServerPlayerListHeaderAndFooter(
                            header != null ? header : "",
                            footer != null ? footer : ""
                    );
            PacketEvents.getAPI().getPlayerManager().sendPacket(handle, wrapper);
        } catch (Throwable t) {
            // Cosmetic only — ignore failures.
        }
    }

}
