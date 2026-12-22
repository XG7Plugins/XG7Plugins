package com.xg7plugins.spigot.actor;

import com.xg7plugins.api.actor.PlatformPlayer;
import com.xg7plugins.api.module.ModuleNotFoundException;
import com.xg7plugins.api.plugin.CorePlugin;
import com.xg7plugins.api.server.MinecraftVersion;
import com.xg7plugins.api.text.Text;
import com.xg7plugins.api.utils.reflection.ReflectionClass;
import com.xg7plugins.api.utils.reflection.ReflectionObject;
import com.xg7plugins.modules.nms.NMSModule;
import com.xg7plugins.spigot.platform.BukkitPlatformAdapter;
import lombok.AllArgsConstructor;
import lombok.Getter;
import net.kyori.adventure.text.serializer.bungeecord.BungeeComponentSerializer;
import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.TextComponent;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.UUID;

@AllArgsConstructor
@Getter
public class BukkitPlatformPlayer implements PlatformPlayer {

    private Player handle;

    @Override
    public String getLocale() {
        //TODO: Version adapter
        return handle.getLocale();
    }

    @Override
    public String getName() {
        return handle.getName();
    }

    @Override
    public UUID getUniqueId() {
        return handle.getUniqueId();
    }

    @Override
    public boolean isOnline() {
        return handle.isOnline();
    }

    @Override
    public <T> T getHandle() {
        return (T) handle;
    }

    @Override
    public boolean hasPermission(String permission) {
        return handle.hasPermission(permission);
    }

    @Override
    public boolean isOp() {
        return handle.isOp();
    }

    @Override
    public void sendMessage(Text text) {
        if (text == null || text.getText() == null || text.getText().isEmpty()) return;

        if (ReflectionClass.of(handle.getClass()).hasMethod("sendRichMessage", String.class)) {
            ReflectionObject.of(handle, org.bukkit.command.CommandSender.class)
                    .getMethod("sendRichMessage", String.class)
                    .invoke(text.getTextRaw());
            return;
        }

        MinecraftVersion version = CorePlugin.get().getPlatform().getMinecraftVersion();
        if (version.isNewerThan(MinecraftVersion.PROTOCOL_1_8)) {
            handle.spigot().sendMessage(BungeeComponentSerializer.get().serialize(text.getComponent()));
            return;
        }

        handle.sendMessage(text.getText());
    }

    @Override
    public void sendActionBar(Text text) {
        if (text == null || text.getText() == null || text.getText().isEmpty()) return;

        MinecraftVersion version = CorePlugin.get().getPlatform().getMinecraftVersion();

        if (version.isNewerThan(MinecraftVersion.PROTOCOL_1_8)) {
            handle.spigot().sendMessage(ChatMessageType.ACTION_BAR, TextComponent.fromLegacyText(text.getText()));
            return;
        }

        if (version.isOlderThan(MinecraftVersion.PROTOCOL_1_8)) {
            sendMessage(text);
            return;
        }

        NMSModule nms = CorePlugin.get().getModule(NMSModule.class).orElseThrow(() -> new ModuleNotFoundException("nms"));
        if (nms.getManager().hasBackend()) {
            nms.getManager().sendActionBar(this, text.getText());
            return;
        }

        sendMessage(text);
    }

    @Override
    public void sendTitle(Text title, Text subtitle, int fadeIn, int stay, int fadeOut) {
        String titleText = title != null && title.getText() != null ? title.getText() : "";
        String subText = subtitle != null && subtitle.getText() != null ? subtitle.getText() : "";
        if (titleText.isEmpty() && subText.isEmpty()) return;

        MinecraftVersion version = CorePlugin.get().getPlatform().getMinecraftVersion();
        if (version.isOlderThan(MinecraftVersion.PROTOCOL_1_8)) {
            if (!titleText.isEmpty()) handle.sendMessage(titleText);
            if (!subText.isEmpty()) handle.sendMessage(subText);
            return;

        }

        if (version.isOlderThan(MinecraftVersion.PROTOCOL_1_13)) {
            handle.sendTitle(titleText, subText);
            return;
        }

        NMSModule nms = CorePlugin.get().getModule(NMSModule.class).orElseThrow(() -> new ModuleNotFoundException("nms"));
        if (nms.getManager().hasBackend()) {
            nms.getManager().sendTitle(this, titleText, subText, fadeIn, stay, fadeOut);
            return;
        }


        handle.sendTitle(titleText, subText, fadeIn, stay, fadeOut);
    }

    @Override
    public boolean isBedrockPlayer() {
        if (!Bukkit.getPluginManager().isPluginEnabled("floodgate")) return false;
        try {
            Object api = ReflectionClass.of("org.geysermc.floodgate.api.FloodgateApi")
                    .getMethod("getInstance")
                    .invoke();
            if (api == null) return false;
            return Boolean.TRUE.equals(
                    ReflectionObject.of(api)
                            .getMethod("isFloodgatePlayer", UUID.class)
                            .invoke(handle.getUniqueId())
            );
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static BukkitPlatformPlayer of(Player player) {
        return (BukkitPlatformPlayer) BukkitPlatformAdapter.wrapPlayer(player);
    }
}
