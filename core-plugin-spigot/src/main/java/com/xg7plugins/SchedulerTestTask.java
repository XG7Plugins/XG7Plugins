package com.xg7plugins;

import com.xg7plugins.api.platform.Platform;
import com.xg7plugins.api.scheduler.Scheduled;
import com.xg7plugins.api.text.Text;

/**
 * Classe de teste do sistema de tasks: agenda um broadcast repetido
 * a cada 5 segundos via anotação @Scheduled.
 * Registrada em SevenCore.onPluginEnable() através do TaskManager.
 */
public class SchedulerTestTask {

    private int executions = 0;
    private int executionsAsync = 0;
    private int executionsAsyncNative = 0;
    private int executionsAsyncExecutor = 0;

    @Scheduled(id = "broadcast-sync", period = "100")
    public void broadcast() {
        executions++;
        Platform.getInstance().broadcastMessage(Text.format(
                "§a[7Core] §7Broadcast de teste §f#" + executions + " §7(§erepetindo a cada 5s§7)"
        ));
    }

    @Scheduled(id = "broadcast-async-native", period = "100", async = true)
    public void broadcastAsyncNative() {
        executionsAsyncNative++;
        Platform.getInstance().broadcastMessage(Text.format(
                "§a[7Core] §7Broadcast de teste async e nativo §f#" + executionsAsyncNative + " §7(§erepetindo a cada 5s§7)"
        ));
    }

    @Scheduled(id = "broadcast-async", period = "5s", isNative = false)
    public void broadcastAsync() {
        executionsAsync++;
        Platform.getInstance().broadcastMessage(Text.format(
                "§a[7Core] §7Broadcast de teste async §f#" + executionsAsync + " §7(§erepetindo a cada 5s§7)"
        ));
    }

    @Scheduled(id = "broadcast-async-executor", period = "5s", executor = "test")
    public void broadcastAsyncExecutor() {
        executionsAsyncExecutor++;
        Platform.getInstance().broadcastMessage(Text.format(
                "§a[7Core] §7Broadcast de teste async com executor §f#" + executionsAsyncExecutor + " §7(§erepetindo a cada 5s§7)"
        ));
    }
}
