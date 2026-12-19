package com.xg7plugins.spigot.actor;

import com.xg7plugins.api.actor.PlatformPlayer;
import com.xg7plugins.api.text.Text;
import com.xg7plugins.spigot.platform.BukkitPlatformAdapter;
import lombok.AllArgsConstructor;
import lombok.Getter;
import net.md_5.bungee.api.ChatMessageType;
import net.md_5.bungee.api.chat.TextComponent;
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
        //TODO: Version adapter
        handle.sendMessage(text.getText());
    }

    @Override
    public void sendActionBar(Text text) {
        //TODO: Version adapter
        handle.spigot().sendMessage(ChatMessageType.ACTION_BAR, new TextComponent(text.getText()));
    }

    @Override
    public void sendTitle(Text title, Text subtitle, int fadeIn, int stay, int fadeOut) {
        //TODO: Version adapter
        handle.sendTitle(title.getText(), subtitle.getText(), fadeIn, stay, fadeOut);
    }

    @Override
    public boolean isBedrockPlayer() {
        //TODO: BEDROCK PLAYER VERIFICATION
        return false;
    }

    public static BukkitPlatformPlayer of(Player player) {
        return (BukkitPlatformPlayer) BukkitPlatformAdapter.wrapPlayer(player);
    }
}
