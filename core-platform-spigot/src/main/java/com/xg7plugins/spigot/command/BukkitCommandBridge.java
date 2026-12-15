package com.xg7plugins.spigot.command;

import com.xg7plugins.api.actor.CommandActor;
import com.xg7plugins.api.actor.PlatformPlayer;
import com.xg7plugins.api.command.CommandManager;
import com.xg7plugins.api.plugin.CorePlugin;
import com.xg7plugins.api.plugin.Plugin;
import com.xg7plugins.spigot.actor.BukkitCommandActor;
import com.xg7plugins.spigot.actor.BukkitPlatformPlayer;
import lombok.RequiredArgsConstructor;
import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;

import java.util.Collections;
import java.util.List;

/**
 * Bridges Bukkit command execution and tab completion into the platform-neutral
 * {@link CommandManager} executor/completer.
 */
@RequiredArgsConstructor
public class BukkitCommandBridge implements CommandExecutor, TabCompleter {

    private final Plugin plugin;

    @Override
    public boolean onCommand(@NotNull CommandSender sender,
                             @NotNull Command cmd,
                             @NotNull String label,
                             @NotNull String[] args) {
        CommandManager manager = plugin.getCommandManager();
        if (manager == null) return true;

        manager.getCommandExecutor().execute(wrap(sender), label, args);
        return true;
    }

    @Override
    public List<String> onTabComplete(@NotNull CommandSender sender,
                                      @NotNull Command cmd,
                                      @NotNull String label,
                                      @NotNull String[] args) {
        CommandManager manager = plugin.getCommandManager();
        if (manager == null) return Collections.emptyList();

        return manager.getTabCompleter().complete(wrap(sender), label, args);
    }

    private CommandActor wrap(CommandSender sender) {
        if (sender instanceof Player) {
            Player player = (Player) sender;
            return CorePlugin.get().getPlatform().getPlayer(player.getUniqueId());
        }

        if (sender == Bukkit.getConsoleSender()) {
            return CorePlugin.get().getPlatform().getConsoleActor();
        }

        return new BukkitCommandActor(sender);
    }
}
