package com.xg7plugins.spigot.command;

import com.xg7plugins.api.utils.StringCases;
import com.xg7plugins.api.command.CommandManager;
import com.xg7plugins.api.command.CommandRegistrar;
import com.xg7plugins.api.command.node.CommandNode;
import com.xg7plugins.api.plugin.Plugin;
import com.xg7plugins.api.utils.reflection.ReflectionClass;
import lombok.Getter;
import org.bukkit.Bukkit;
import org.bukkit.command.CommandMap;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.stream.Collectors;

/**
 * Registers {@link CommandNode} roots into the Bukkit {@link CommandMap} and
 * keeps track of them so they can be unregistered when a plugin disables.
 */
@Getter
public class BukkitCommandRegistrar implements CommandRegistrar {

    private final Map<Plugin, List<PluginCommand>> registeredCommands = new ConcurrentHashMap<>();
    private final Map<Plugin, BukkitCommandBridge> bridges = new ConcurrentHashMap<>();

    private CommandMap commandMap;
    private Field knownCommandsField;

    @Override
    public void register(Plugin plugin, CommandNode root) {
        JavaPlugin javaPlugin = plugin.getHandle(JavaPlugin.class);
        if (javaPlugin == null) {
            plugin.getPluginLogger().warn("commands",
                    "Cannot register command /" + root.getId() + ": plugin handle is not a JavaPlugin.");
            return;
        }

        CommandMap map = resolveCommandMap();
        BukkitCommandBridge bridge = bridges.computeIfAbsent(plugin, BukkitCommandBridge::new);

        PluginCommand command = createPluginCommand(root.getId(), javaPlugin);
        command.setExecutor(bridge);
        command.setTabCompleter(bridge);

        if (root.getDescription() != null && !root.getDescription().isEmpty()) {
            command.setDescription(root.getDescription());
        }

        command.setAliases(resolveAliases(plugin, root));

        String fallbackPrefix = StringCases.toLowerCase(plugin.id());
        boolean registered = map.register(fallbackPrefix, command);

        registeredCommands
                .computeIfAbsent(plugin, p -> new CopyOnWriteArrayList<>())
                .add(command);

        plugin.getPluginLogger().info("commands",
                (registered ? "Registered" : "Registered with fallback prefix") +
                        " Bukkit command: /" + root.getId() +
                        (command.getAliases().isEmpty() ? "" : " aliases=" + command.getAliases()));
    }

    @Override
    public void unregister(Plugin plugin, CommandNode root) {
        List<PluginCommand> commands = registeredCommands.get(plugin);
        if (commands == null || commands.isEmpty()) return;

        CommandMap map = resolveCommandMap();

        commands.removeIf(cmd -> {
            if (cmd.getName().equalsIgnoreCase(root.getId())) {
                unregisterFromBukkit(map, cmd);
                return true;
            }
            return false;
        });

        if (commands.isEmpty()) {
            registeredCommands.remove(plugin);
            bridges.remove(plugin);
        }
    }

    @Override
    public void unregisterAll(Plugin plugin) {
        List<PluginCommand> commands = registeredCommands.remove(plugin);
        bridges.remove(plugin);

        if (commands == null || commands.isEmpty()) return;

        CommandMap map = resolveCommandMap();
        for (PluginCommand command : commands) {
            unregisterFromBukkit(map, command);
        }

        plugin.getPluginLogger().info("commands",
                "Unregistered " + commands.size() + " Bukkit command(s) for " + plugin.id());
    }

    private void unregisterFromBukkit(CommandMap map, PluginCommand command) {
        command.unregister(map);

        try {
            Map<String, org.bukkit.command.Command> knownCommands = getKnownCommands(map);
            if (knownCommands != null) {
                knownCommands.entrySet().removeIf(entry -> entry.getValue() == command);
            }
        } catch (Exception e) {
            throw new IllegalStateException("Failed to unregister Bukkit command: " + command.getName(), e);
        }
    }

    @SuppressWarnings("unchecked")
    private Map<String, org.bukkit.command.Command> getKnownCommands(CommandMap map) throws Exception {
        if (knownCommandsField == null) {
            Class<?> current = map.getClass();
            while (current != null && current != Object.class) {
                try {
                    Field field = current.getDeclaredField("knownCommands");
                    field.setAccessible(true);
                    knownCommandsField = field;
                    break;
                } catch (NoSuchFieldException ignored) {
                    current = current.getSuperclass();
                }
            }
        }
        return knownCommandsField != null
                ? (Map<String, org.bukkit.command.Command>) knownCommandsField.get(map)
                : null;
    }

    private List<String> resolveAliases(Plugin plugin, CommandNode root) {
        List<String> aliases = new ArrayList<>(root.getAliases());

        CommandManager manager = plugin.getCommandManager();
        if (manager != null && manager.getAliasProvider() != null) {
            aliases.addAll(manager.getAliasProvider().provide(plugin, root));
        }

        return aliases.stream()
                .filter(alias -> alias != null && !alias.isEmpty())
                .filter(alias -> !alias.equalsIgnoreCase(root.getId()))
                .map(StringCases::toLowerCase)
                .distinct()
                .collect(Collectors.toList());
    }

    private PluginCommand createPluginCommand(String name, JavaPlugin owner) {
        return (PluginCommand) ReflectionClass.of(PluginCommand.class)
                .getConstructor(String.class, org.bukkit.plugin.Plugin.class)
                .newInstance(name, owner)
                .getObject();
    }

    private CommandMap resolveCommandMap() {
        if (commandMap != null) return commandMap;

        try {
            Object server = Bukkit.getServer();

            try {
                Method getCommandMap = server.getClass().getMethod("getCommandMap");
                commandMap = (CommandMap) getCommandMap.invoke(server);
            } catch (NoSuchMethodException e) {
                Field field = server.getClass().getDeclaredField("commandMap");
                field.setAccessible(true);
                commandMap = (CommandMap) field.get(server);
            }
        } catch (Exception e) {
            throw new IllegalStateException("Failed to access Bukkit CommandMap", e);
        }

        if (commandMap == null) {
            throw new IllegalStateException("Bukkit CommandMap is null");
        }

        return commandMap;
    }
}