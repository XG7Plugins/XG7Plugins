package com.xg7plugins.spigot.command;

import com.xg7plugins.api.utils.StringCases;
import com.xg7plugins.api.actor.CommandActor;
import com.xg7plugins.api.command.CommandManager;
import com.xg7plugins.api.command.node.CommandNode;
import com.xg7plugins.api.event.Listener;
import com.xg7plugins.api.event.handlers.EventHandler;
import com.xg7plugins.api.plugin.Plugin;
import com.xg7plugins.spigot.actor.BukkitCommandActor;
import com.xg7plugins.spigot.platform.BukkitPlatformAdapter;
import lombok.AllArgsConstructor;
import org.bukkit.entity.Player;
import org.bukkit.event.player.PlayerCommandSendEvent;
import org.bukkit.event.server.TabCompleteEvent;

import java.util.HashSet;
import java.util.Set;
import java.util.function.Supplier;

@AllArgsConstructor
public class BukkitRootCommandListener implements Listener {

    private final Plugin plugin;
    private final Supplier<Boolean> canRegister;

    @Override
    public boolean shouldRegister() {
        return canRegister.get();
    }

    @EventHandler
    public void onCommandSend(PlayerCommandSendEvent event) {
        CommandManager manager = plugin.getCommandManager();
        if (manager == null) return;

        CommandActor actor = BukkitPlatformAdapter.wrapPlayer(event.getPlayer());
        Set<String> allowedRoots = new HashSet<>(manager.getTabCompleter().completeRootCommands(actor, ""));
        Set<String> allPluginLabels = collectAllPluginLabels(manager);
        String prefix = StringCases.toLowerCase(plugin.id()) + ":";

        event.getCommands().removeIf(cmd -> {
            String lower = StringCases.toLowerCase(cmd);
            if (!allPluginLabels.contains(lower)) return false;

            String stripped = lower.startsWith(prefix) ? lower.substring(prefix.length()) : lower;
            return !allowedRoots.contains(stripped);
        });
    }

    @EventHandler
    public void onTabComplete(TabCompleteEvent event) {
        String buffer = event.getBuffer();
        boolean isConsole = !(event.getSender() instanceof Player);

        if (!isConsole && !buffer.startsWith("/")) return;
        if (buffer.contains(" ")) return;

        CommandManager manager = plugin.getCommandManager();
        if (manager == null) return;

        CommandActor actor = BukkitCommandActor.of(event.getSender());
        String currentInput = buffer.startsWith("/") ? buffer.substring(1) : buffer;

        Set<String> allPluginLabels = collectAllPluginLabels(manager);
        String prefix = StringCases.toLowerCase(plugin.id()) + ":";

        event.getCompletions().removeIf(s -> {
            String clean = s.startsWith("/") ? StringCases.toLowerCase(s.substring(1)) : StringCases.toLowerCase(s);
            return allPluginLabels.contains(clean);
        });

        boolean hasPrefix = StringCases.toLowerCase(currentInput).startsWith(prefix);
        String lookupInput = hasPrefix ? currentInput.substring(prefix.length()) : currentInput;

        boolean keepSlash = !isConsole && (event.getCompletions().isEmpty() || event.getCompletions().get(0).startsWith("/"));
        for (String candidate : manager.getTabCompleter().completeRootCommands(actor, lookupInput)) {
            String label = hasPrefix ? prefix + candidate : candidate;
            event.getCompletions().add(keepSlash ? "/" + label : label);
        }
    }

    private Set<String> collectAllPluginLabels(CommandManager manager) {
        String prefix = StringCases.toLowerCase(plugin.id()) + ":";
        Set<String> labels = new HashSet<>();
        for (CommandNode root : manager.getRootCommands().values()) {
            labels.add(StringCases.toLowerCase(root.getId()));
            labels.add(prefix + StringCases.toLowerCase(root.getId()));
            for (String alias : root.getAliases()) {
                labels.add(StringCases.toLowerCase(alias));
                labels.add(prefix + StringCases.toLowerCase(alias));
            }
        }
        return labels;
    }

}
