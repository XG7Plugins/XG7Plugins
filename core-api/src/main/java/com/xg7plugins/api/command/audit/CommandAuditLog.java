package com.xg7plugins.api.command.audit;

import com.xg7plugins.api.command.CommandManager;
import com.xg7plugins.api.command.CommandState;
import com.xg7plugins.api.command.processor.CommandExecutionContext;
import lombok.Getter;
import lombok.Setter;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

public class CommandAuditLog {


    private final CommandManager manager;
    private final Deque<CommandAuditEntry> entries = new ArrayDeque<>();

    @Setter
    @Getter
    private volatile boolean enabled = true;

    @Getter
    @Setter
    private volatile int maxEntries = 50;

    public CommandAuditLog(CommandManager manager) {
        this.manager = manager;
    }

    public void record(CommandExecutionContext context, long durationMs) {
        if (context == null || context.getNode() == null) return;
        if (!context.isAuditForced() && !enabled) return;

        CommandState state = context.getState() != null ? context.getState() : CommandState.FINE;

        String methodName = null;
        if (context.getCommandMethod() != null) methodName = context.getCommandMethod().getMethod().getMethod().getName();

        CommandAuditEntry entry = new CommandAuditEntry(
                System.currentTimeMillis(),
                context.getActor().getName(),
                context.getActor().isPlayer(),
                context.getCommand(),
                context.getNode().getCommandPath(),
                methodName,
                state.getStatusCode(),
                state.isError(),
                context.isAsync(),
                context.getState() == CommandState.PENDING,
                durationMs
        );

        synchronized (entries) {
            entries.addLast(entry);
            while (entries.size() > maxEntries) {
                entries.removeFirst();
            }
        }

        manager.getPlugin().getPluginLogger().info("audit", entry.format());
    }

    public List<CommandAuditEntry> getEntries() {
        synchronized (entries) {
            return new ArrayList<>(entries);
        }
    }

    public void clear() {
        synchronized (entries) {
            entries.clear();
        }
    }
}
