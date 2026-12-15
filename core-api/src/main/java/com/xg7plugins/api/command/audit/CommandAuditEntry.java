package com.xg7plugins.api.command.audit;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

@Getter
@AllArgsConstructor
public class CommandAuditEntry {

    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm:ss");

    private final long timestamp;
    private final String actorName;
    private final boolean player;
    private final String command;
    private final String target;
    private final String method;
    private final String statusCode;
    private final boolean error;
    private final boolean async;
    private final boolean pending;
    private final long durationMs;

    public String getTime() {
        return LocalDateTime.ofInstant(Instant.ofEpochMilli(timestamp), ZoneId.systemDefault()).format(TIME_FORMAT);
    }

    public String format() {
        StringBuilder builder = new StringBuilder();
        builder.append("§8[§7").append(getTime()).append("§8] ");

        if (async) builder.append("§8[§7").append("ASYNC").append("§8] ");

        builder.append("§b").append(actorName).append(player ? " §7(player)" : " §7(console)");
        builder.append(" §7-> §e/").append(command);

        if (pending) {
            builder.append(" §bPROCESSING...");
            builder.append(" §8").append(durationMs).append("ms");
            return builder.toString();
        }

        builder.append(" §8(§7").append(target);
        if (method != null && !method.isEmpty()) {
            builder.append(" §8-> §f").append(method);
        }
        builder.append("§8)");
        builder.append(" §7-> ").append(error ? "§c" : "§a").append(statusCode);
        builder.append(" §8").append(durationMs).append("ms");
        return builder.toString();
    }
}
