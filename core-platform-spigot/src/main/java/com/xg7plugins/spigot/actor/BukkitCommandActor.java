package com.xg7plugins.spigot.actor;

import com.xg7plugins.api.actor.CommandActor;
import com.xg7plugins.api.text.Text;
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
    public void sendMessage(Text text) {
        handle.sendMessage(text.getText());
    }

}
