package com.xg7plugins.api.command.impl;

import com.xg7plugins.api.actor.CommandActor;
import com.xg7plugins.api.command.Command;
import com.xg7plugins.api.command.CommandState;
import com.xg7plugins.api.command.annotation.CommandInfo;
import com.xg7plugins.api.command.annotation.CoreCommand;
import com.xg7plugins.api.command.annotation.Default;
import com.xg7plugins.api.command.annotation.SubcommandInfo;
import com.xg7plugins.api.command.annotation.arguments.SuggestFrom;
import com.xg7plugins.api.plugin.CorePlugin;
import com.xg7plugins.api.plugin.Plugin;
import com.xg7plugins.api.tasks.Scheduled;
import com.xg7plugins.api.tasks.TaskManager;
import com.xg7plugins.api.text.Text;
import com.xg7plugins.api.utils.Pair;
import com.xg7plugins.api.utils.PluginKey;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@CommandInfo(
        id = "tasks",
        description = "Manages registered timer tasks",
        permission = "xg7plugins.command.tasks"
)
@CoreCommand
public class TaskCommand implements Command {

    private final TaskManager taskManager = CorePlugin.get().getTaskManager();
    private final Plugin plugin;


    public TaskCommand(Plugin plugin) {
        this.plugin = plugin;
        plugin.getCommandManager().registerSuggestionProvider("timer_task_ids", actor ->
                taskManager.getTimerTasks().keySet().stream()
                        .map(PluginKey::toString)
                        .sorted()
                        .collect(Collectors.toList()));

    }

    @Default
    public CommandState onDefault(CommandActor actor) {
        List<Map.Entry<PluginKey, TaskManager.RegisteredTimerTask>> tasks =
                new ArrayList<>(taskManager.getTimerTasks().entrySet());

        if (tasks.isEmpty()) {
            sendMessage(actor, "&7No timer tasks registered.");
            return CommandState.FINE;
        }

        tasks.sort(Comparator.comparing(entry -> entry.getKey().toString()));

        actor.sendMessage(Text.format("&8--- &bRegistered timer tasks &8---"));
        for (Map.Entry<PluginKey, TaskManager.RegisteredTimerTask> entry : tasks) {
            TaskManager.RegisteredTimerTask task = entry.getValue();
            actor.sendMessage(Text.format("&7- &b" + entry.getKey()
                    + " &8[&f" + task.getTaskState().name() + "&8]"));
        }
        return CommandState.FINE;
    }

    @SubcommandInfo(
            value = "delete <id>",
            description = "Deletes a timer task from the registry",
            permission = "xg7plugins.command.tasks"
    )
    public CommandState delete(CommandActor actor, @SuggestFrom("timer_task_ids") String id) {
        TaskManager.RegisteredTimerTask task;
        try {
            task = taskManager.getTimerTask(id);
        } catch (IllegalArgumentException e) {
            return notFound(id);
        }
        if (task == null) return notFound(id);

        taskManager.deleteTimerTask(id);

        if (plugin != null) {
            plugin.getPluginLogger().warn("tasks", "Task " + id + " was deleted by " + actor.getName());
        }

        sendMessage(actor, "&aTask &b" + id + " &awas deleted.");
        return CommandState.FINE;
    }

    @SubcommandInfo(
            value = "restart <id>",
            description = "Restarts a stopped timer task",
            permission = "xg7plugins.command.tasks"
    )
    public CommandState restart(CommandActor actor, @SuggestFrom("timer_task_ids") String id) {
        TaskManager.RegisteredTimerTask task;
        try {
            task = taskManager.getTimerTask(id);
        } catch (IllegalArgumentException e) {
            return notFound(id);
        }
        if (task == null) return notFound(id);

        if (task.isRunning()) {
            return CommandState.error(plugin, "task-already-running",
                    " &cTask &e%id% &cis already running!", Pair.of("id", id));
        }

        taskManager.startTimerTask(id);

        if (plugin != null) {
            plugin.getPluginLogger().warn("tasks", "Task " + id + " was restarted by " + actor.getName());
        }

        sendMessage(actor, "&aTask &b" + id + " &awas restarted.");
        return CommandState.FINE;
    }

    @SubcommandInfo(
            value = "stop <id>",
            description = "Stops a running timer task",
            permission = "xg7plugins.command.tasks"
    )
    public CommandState stop(CommandActor actor, @SuggestFrom("timer_task_ids") String id) {
        TaskManager.RegisteredTimerTask task;
        try {
            task = taskManager.getTimerTask(id);
        } catch (IllegalArgumentException e) {
            return notFound(id);
        }
        if (task == null) return notFound(id);

        if (!task.isRunning()) {
            return CommandState.error(plugin, "task-already-stopped",
                    " &cTask &e%id% &cis already stopped!", Pair.of("id", id));
        }

        taskManager.cancelTimerTask(id);

        if (plugin != null) {
            plugin.getPluginLogger().warn("tasks", "Task " + id + " was stopped by " + actor.getName());
        }

        sendMessage(actor, "&aTask &b" + id + " &awas stopped.");
        return CommandState.FINE;
    }

    @SubcommandInfo(
            value = "see <id>",
            description = "Shows detailed information about a timer task",
            permission = "xg7plugins.command.tasks"
    )
    public CommandState see(CommandActor actor, @SuggestFrom("timer_task_ids") String id) {

        TaskManager.RegisteredTimerTask task;
        try {
            task = taskManager.getTimerTask(id);
        } catch (IllegalArgumentException e) {
            return notFound(id);
        }
        if (task == null) return notFound(id);

        Scheduled meta = task.getMeta();

        actor.sendMessage(Text.format("&8--- &bTask " + id + " &8---"));
        actor.sendMessage(Text.format("&7State: &f" + task.getTaskState().name()));
        actor.sendMessage(Text.format("&7Plugin: &f" + task.getPlugin().id()));
        actor.sendMessage(Text.format("&7Delay: &f" + meta.delay()));
        actor.sendMessage(Text.format("&7Period: &f" + meta.period()));
        actor.sendMessage(Text.format("&7Async: &f" + meta.async()));
        actor.sendMessage(Text.format("&7Native: &f" + meta.isNative()));
        actor.sendMessage(Text.format("&7Executor: &f"
                + (meta.executor().trim().isEmpty() ? "default" : meta.executor())));
        return CommandState.FINE;
    }
    private CommandState notFound(String id) {
        return CommandState.error(plugin, "task-not-found",
                " &cTask &e%id% &cwas not found!", Pair.of("id", id));
    }

    private void sendMessage(CommandActor actor, String message) {
        String prefix = plugin != null ? plugin.getPrefix() : "";
        actor.sendMessage(Text.format("&8[&b" + prefix + "&8] &r" + message));
    }

}
