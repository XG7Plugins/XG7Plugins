package com.xg7plugins.spigot.actor;

import com.xg7plugins.api.actor.CommandActor;
import com.xg7plugins.api.text.Text;
import com.xg7plugins.spigot.platform.BukkitPlatformAdapter;
import lombok.AllArgsConstructor;
import lombok.Getter;
import org.bukkit.command.CommandSender;

@Getter
@AllArgsConstructor
public class BukkitCommandActor implements CommandActor {

    private final CommandSender handle;

    @Override
    public String getName() {
        return handle.getName();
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
        handle.sendMessage(text.getText());
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T> T getHandle() {
        return (T) handle;
    }

    public static BukkitCommandActor of(CommandSender sender) {
        return (BukkitCommandActor) BukkitPlatformAdapter.wrapSender(sender);
    }

}
