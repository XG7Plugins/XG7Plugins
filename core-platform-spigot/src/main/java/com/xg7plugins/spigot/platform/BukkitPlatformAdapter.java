package com.xg7plugins.spigot.platform;

import com.xg7plugins.api.actor.CommandActor;
import com.xg7plugins.api.actor.PlatformPlayer;
import com.xg7plugins.api.event.EventPriority;
import com.xg7plugins.api.platform.PlatformAdapter;
import com.xg7plugins.api.plugin.CorePlugin;
import lombok.AllArgsConstructor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

@AllArgsConstructor
public class BukkitPlatformAdapter implements PlatformAdapter {

    public static org.bukkit.event.EventPriority toBukkit(EventPriority priority) {
        return priority.toEnum(org.bukkit.event.EventPriority.class);
    }

    public static PlatformPlayer wrapPlayer(org.bukkit.entity.Player player) {
        return CorePlugin.get().getPlatform().getPlayer(player);
    }
    public static CommandActor wrapSender(CommandSender sender) {
        return sender instanceof Player ? CorePlugin.get().getPlatform().getPlayer(sender) : CorePlugin.get().getPlatform().getConsoleActor();
    }

}
