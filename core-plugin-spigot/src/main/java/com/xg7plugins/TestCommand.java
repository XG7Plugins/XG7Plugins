package com.xg7plugins;

import com.xg7plugins.api.utils.StringCases;
import com.xg7plugins.api.actor.CommandActor;
import com.xg7plugins.api.actor.PlatformPlayer;
import com.xg7plugins.api.command.Command;
import com.xg7plugins.api.command.CommandState;
import com.xg7plugins.api.command.SubCommand;
import com.xg7plugins.api.command.annotation.CommandInfo;
import com.xg7plugins.api.command.annotation.Default;
import com.xg7plugins.api.command.annotation.SubcommandInfo;
import com.xg7plugins.api.command.annotation.arguments.Guloso;
import com.xg7plugins.api.command.annotation.arguments.SuggestFrom;
import com.xg7plugins.api.command.annotation.arguments.Suggestions;
import com.xg7plugins.api.command.annotation.conditions.OnlyConsole;
import com.xg7plugins.api.command.annotation.conditions.OnlyPlayer;
import com.xg7plugins.api.command.annotation.processors.Async;
import com.xg7plugins.api.command.annotation.processors.AuditLog;
import com.xg7plugins.api.platform.Platform;
import com.xg7plugins.api.plugin.CorePlugin;
import com.xg7plugins.api.plugin.Plugin;
import com.xg7plugins.api.services.cooldown.command.Cooldown;
import com.xg7plugins.api.services.countdown.command.confirm.Confirm;
import com.xg7plugins.api.services.countdown.command.confirm.ConfirmState;
import com.xg7plugins.api.services.countdown.command.warmup.Warmup;
import com.xg7plugins.api.services.countdown.command.warmup.WarmupState;
import com.xg7plugins.api.tasks.ScheduledTask;
import com.xg7plugins.api.tasks.TaskManager;
import com.xg7plugins.api.text.Text;
import com.xg7plugins.api.utils.time.Time;
import com.xg7plugins.modules.cache.Cache;
import com.xg7plugins.modules.cache.CacheManager;
import com.xg7plugins.modules.cache.CacheOptions;
import com.xg7plugins.spigot.platform.BukkitPlatform;
import org.bukkit.entity.Entity;

import java.lang.reflect.Field;
import java.util.concurrent.atomic.AtomicInteger;

@CommandInfo(
        id = "testcmd",
        aliases = {"tc", "teste"},
        description = "Comando completo para validar todas as features da API",
        permission = "",
        subcommands = {TestCommand.ExternalSubCommand.class}
)
public class TestCommand implements Command {

    private final Cache<String, String> testCache;

    public TestCommand(CacheManager cacheManager) {
        this.testCache = cacheManager.create(
                CorePlugin.get().getHost(),
                "test",
                CacheOptions.builder().expireTime(Time.seconds(10)).expireAfterWrite(true).localOnly(true).build()
        );
    }


    public enum TestMode {
        FAST, SAFE, DEBUG
    }

    // 1. @Default sem argumentos (roda ao digitar /testcmd)
    @Default
    public CommandState onRootDefault(CommandActor actor) {
        actor.sendMessage("§a[Teste] §fExecutou o §e@Default §fsem argumentos! Use §e/testcmd help §fpara ver as opções.");
        return CommandState.FINE;
    }

    // 2. @Default com argumento opcional + @Suggestions estático (roda ao digitar /testcmd FAST ou /testcmd DEBUG)
    @Default("<mode>")
    public CommandState onRootWithMode(CommandActor actor,
                                       @Suggestions({"FAST", "SAFE", "DEBUG"}) TestMode mode) {
        TestMode resolved = (mode != null) ? mode : TestMode.SAFE;
        actor.sendMessage("§a[Teste] §fExecutou §e@Default [mode] §fcom enum: §b" + resolved.name());
        return CommandState.FINE;
    }

    // 3. Overload de Subcomando (Assinatura A - Mais específica: 2 args, 1º é PlayerActor)
    // Teste: /testcmd send <jogador> <mensagem...>
    @SubcommandInfo(
            value = "send <target> <message>",
            aliases = {"enviar", "msg"},
            description = "Envia uma mensagem direta para um jogador (Overload 1)"
    )
    public CommandState onSendToPlayer(CommandActor actor, PlatformPlayer target, @Guloso String message) {
        actor.sendMessage("§a[Overload 1 - Player] §fEnviado para §e" + target.getName() + "§f: " + message);
        target.sendMessage("§b[Mensagem de " + actor.getName() + "] §f" + message);
        return CommandState.FINE;
    }

    // 4. Overload de Subcomando (Assinatura B - Fallback: 1 arg @Guloso)
    // Teste: /testcmd send <mensagem...> (quando o 1º token NÃO for um jogador online, cai aqui!)
    @SubcommandInfo(
            value = "send <message>",
            description = "Envia um broadcast global (Overload 2 - Fallback)"
    )
    public CommandState onSendBroadcast(CommandActor actor, @Guloso int message) {
        Platform.getInstance().broadcastMessage(Text.format("§a[Overload 2 - Broadcast] §fMensagem global: §e" + message));
        return CommandState.FINE;
    }

    // 5. Argumentos obrigatórios + opcionais + primitivos + @SuggestFrom
    // Teste: /testcmd give <player> <amount> [reason]
    @SubcommandInfo(
            value = "give <player> <amount> [reason]",
            description = "Testa tipos primitivos (int), argumentos opcionais e @SuggestFrom",
            permission = "xg7plugins.test.give"
    )
    @AuditLog
    public CommandState onGive(CommandActor actor,
                               PlatformPlayer target,
                               @Suggestions({"1", "10", "100"}) int amount,
                               @SuggestFrom("reload_causes") @Guloso String reason) {
        String finalReason = (reason == null || reason.isEmpty()) ? "Sem motivo" : reason;
        actor.sendMessage("§a[Teste Give] §fDeu §e" + amount + " §fpara §b" + target.getName() + " §7(" + finalReason + ")");
        return CommandState.FINE;
    }

    // 6. Condições de ambiente (@OnlyPlayer vs @OnlyConsole no MESMO subcomando!)
    // Teste: /testcmd env (como jogador cai no 1º; pelo console cai no 2º; no TAB cada um vê só o seu)
    @OnlyPlayer
    @SubcommandInfo(
            value = "env",
            description = "Executa lógica exclusiva de Jogador"
    )
    public CommandState onEnvPlayer(PlatformPlayer player) {
        player.sendMessage("§a[Ambiente] §fVocê executou como §eJOGADOR§f!");
        return CommandState.FINE;
    }

    @OnlyConsole
    @SubcommandInfo(
            value = "env",
            description = "Executa lógica exclusiva de Console"
    )
    public CommandState onEnvConsole(CommandActor console) {
        console.sendMessage("§a[Ambiente] §fVocê executou pelo §eCONSOLE§f!");
        return CommandState.FINE;
    }

    // 7. Teste de erro customizado / CommandState de falha
    // Teste: /testcmd fail
    @Async
    @SubcommandInfo(
            value = "fail",
            description = "Testa o retorno de um CommandState de erro"
    )
    public CommandState onFail(CommandActor actor) {
        return CommandState.error("unknown-reload-cause");
    }

    // 8. Sistema de tasks: sync + as 3 opções de agendamento assíncrono + getScheduledTasks()
    // Teste: /testcmd tasks e /testcmd tasks cancel
    @SubcommandInfo(
            value = "tasks [action]",
            aliases = {"tarefas"},
            description = "Agenda tasks de teste: sync, as 3 opções async e nativas da plataforma"
    )
    public CommandState onTasks(CommandActor actor, @Suggestions({"cancel"}) String action) {
        Plugin plugin = CorePlugin.get().getHost();
        TaskManager taskManager = CorePlugin.get().getTaskManager();

        if (action != null && action.equalsIgnoreCase("cancel")) {
            taskManager.cancelAll(plugin);
            actor.sendMessage("§a[Tasks] §fTodas as tasks de §b" + plugin.id()
                    + " §fforam canceladas. Ativas agora: §e" + plugin.getScheduledTasks().size());
            return CommandState.FINE;
        }

        actor.sendMessage("§6=== §eTeste do sistema de Tasks §6===");

        // --- SYNC ---
        ScheduledTask syncDelayed = taskManager.scheduleSync(plugin, 40L, () ->
                actor.sendMessage("§a[Sync] §fTask única executada após 2s!"));
        actor.sendMessage("§7- §fSync única (delay 2s): §b" + syncDelayed.getId());

        ScheduledTask syncRepeating = taskManager.scheduleSyncRepeating(plugin, 0L, 100L, t ->
                actor.sendMessage("§a[Sync] §fRepetindo a cada 5s → §b" + t.getId()));
        actor.sendMessage("§7- §fSync repetindo (5s): §b" + syncRepeating.getId());

        // --- ASYNC: as 3 opções ---
        taskManager.runAsync(() ->
                actor.sendMessage("§b[Async 1/3] §fImediato no pool padrão de threads!"));
        actor.sendMessage("§7- §fAsync imediato (runAsync): §aagendado");

        ScheduledTask asyncDelayed = taskManager.scheduleAsync(plugin, Time.seconds(3), () ->
                actor.sendMessage("§b[Async 2/3] §fExecutado com delay de 3s no pool padrão!"));
        actor.sendMessage("§7- §fAsync com delay (3s): §b" + asyncDelayed.getId());

        ScheduledTask asyncRepeating = taskManager.scheduleAsyncRepeating(plugin, Time.seconds(1), Time.seconds(5), t ->
                actor.sendMessage("§b[Async 3/3] §fRepetindo a cada 5s no pool padrão!"));
        actor.sendMessage("§7- §fAsync repetindo (5s): §b" + asyncRepeating.getId());

        // --- ASYNC nativo da plataforma ---
        taskManager.runAsyncNative(plugin, () ->
                actor.sendMessage("§d[Async Nativo] §fExecutado pelo scheduler nativo da plataforma!"));
        actor.sendMessage("§7- §fAsync nativo (plataforma): §aagendado");

        AtomicInteger seconds = new AtomicInteger();

        ScheduledTask syncRepeatingCancel = taskManager.scheduleSyncRepeating(plugin, 0L, 100L, t -> {

            if (t.isCancelled()) {
                actor.sendMessage("§b§lAinda aqui?");
                return;
            }

            actor.sendMessage("§a[SyncCancel/" +  seconds.incrementAndGet() + "] §fRepetindo a cada 5s → §b" + t.getId());

            if (seconds.get() == 5) {
                t.cancel();
            }
        });
        actor.sendMessage("§7- §fSync repetindo (5s): §b" + syncRepeatingCancel.getId());


        actor.sendMessage("§6Tasks ativas de §e" + plugin.id() + "§6: §b" + plugin.getScheduledTasks().size());
        return CommandState.FINE;
    }

    // 9. Teste de Folia: plataforma + threads do scheduler (sync, entity, region, async)
    // Teste: /testcmd folia e /testcmd folia cancel
    @SubcommandInfo(
            value = "folia [action]",
            aliases = {"fl"},
            description = "Valida o scheduler em Folia (e o fallback em Bukkit) reportando as threads"
    )
    public CommandState onFolia(CommandActor actor, @Suggestions({"cancel"}) String action) {
        Plugin plugin = CorePlugin.get().getHost();
        TaskManager taskManager = CorePlugin.get().getTaskManager();
        Platform platform = Platform.getInstance();

        if (action != null && action.equalsIgnoreCase("cancel")) {
            taskManager.cancelAll(plugin);
            actor.sendMessage("§a[Folia] §fTodas as tasks de §b" + plugin.id()
                    + " §fforam canceladas. Ativas agora: §e" + plugin.getScheduledTasks().size());
            return CommandState.FINE;
        }

        actor.sendMessage("§6=== §eTeste Folia/Bukkit §6===");
        actor.sendMessage("§7- §fPlataforma: §b" + platform.getPlatformType()
                + " §7(" + platform.getScheduler().getClass().getSimpleName() + ")");
        actor.sendMessage("§7- §fFolia no servidor: §b" + (BukkitPlatform.isFolia() ? "SIM" : "NÃO"));
        actor.sendMessage("§7- §fThread do comando: §b" + Thread.currentThread().getName());

        // --- SYNC: GlobalRegionScheduler no Folia / Server thread no Bukkit ---
        taskManager.scheduleSync(plugin, 20L, () ->
                report(plugin, actor, "§a[Sync]", Thread.currentThread().getName()));

        // --- ENTITY + REGION: EntityScheduler/RegionScheduler no Folia / fallback sync no Bukkit ---
        Object handle = actor.getHandle();
        System.out.println("[FOLIA] handle=" + handle + " class="
                + (handle == null ? "null" : handle.getClass().getName())
                + " isEntity=" + (handle instanceof Entity));
        if (handle instanceof Entity) {
            ScheduledTask entityTask = taskManager.scheduleAt(plugin, handle, 0L, () ->
                    report(plugin, actor, "§b[Entity]", Thread.currentThread().getName()));
            ScheduledTask regionTask = taskManager.scheduleAt(plugin, ((Entity) handle).getLocation(), 20L, () ->
                    report(plugin, actor, "§d[Region]", Thread.currentThread().getName()));
            System.out.println("[FOLIA] entityTask state=" + entityTask.getState()
                    + " regionTask state=" + regionTask.getState());
            System.out.println("[FOLIA] entityScheduler right after schedule: " + dumpEntityScheduler(handle));
            taskManager.scheduleSync(plugin, 60L, () -> System.out.println("[FOLIA] entityScheduler @3s: "
                    + dumpEntityScheduler(handle)
                    + " | entityTask=" + entityTask.getState() + " regionTask=" + regionTask.getState()));
        } else {
            actor.sendMessage("§7- §fEntity/Region: §7pulado (executor não é jogador)");
        }

        // --- ASYNC nativo: AsyncScheduler no Folia / scheduler assíncrono do Bukkit ---
        taskManager.runAsyncNative(plugin, () ->
                report(plugin, actor, "§e[Async Nativo]", Thread.currentThread().getName()));
        taskManager.scheduleAsyncNative(plugin, 40L, () ->
                report(plugin, actor, "§e[Async Nativo com delay]", Thread.currentThread().getName()));

        // --- SYNC repetindo que se auto-cancela após 5 execuções ---
        AtomicInteger runs = new AtomicInteger();
        ScheduledTask repeating = taskManager.scheduleSyncRepeating(plugin, 20L, 20L, t -> {
            int current = runs.incrementAndGet();
            actor.sendMessage("§a[Sync Repetindo/" + current + "] §fthread §b"
                    + Thread.currentThread().getName() + " §7→ §b" + t.getId());
            if (current >= 5) {
                t.cancel();
                actor.sendMessage("§a[Sync Repetindo] §fAuto-cancelada após 5 execuções.");
            }
        });
        actor.sendMessage("§7- §fSync repetindo (1s): §b" + repeating.getId());

        actor.sendMessage("§6Tasks ativas de §e" + plugin.id() + "§6: §b" + plugin.getScheduledTasks().size());
        return CommandState.FINE;
    }

    // Volta para uma thread segura (entity do jogador no Folia) antes de enviar a mensagem
    private void report(Plugin plugin, CommandActor actor, String tag, String thread) {
        String message = tag + " §fexecutou na thread §b" + thread;
        Object handle = actor.getHandle();
        System.out.println("[FOLIA-REPORT] " + tag.replace("§", "") + " fired on " + thread
                + " -> hop=" + (handle instanceof Entity ? "entity" : "sync"));

        if (handle instanceof Entity) {
            CorePlugin.get().getTaskManager().runAt(plugin, handle, () -> actor.sendMessage(message));
            return;
        }
        CorePlugin.get().getTaskManager().runSync(plugin, () -> actor.sendMessage(message));
    }

    private static String dumpEntityScheduler(Object handle) {
        try {
            Field f = handle.getClass().getField("taskScheduler");
            Object sched = f.get(handle);
            Class<?> c = sched.getClass();
            StringBuilder sb = new StringBuilder();
            for (String name : new String[]{"tickCount", "scheduledList", "oneTimeDelayed"}) {
                Field sf = c.getDeclaredField(name);
                sf.setAccessible(true);
                Object v = sf.get(sched);
                sb.append(name).append("=").append(v).append(" ");
            }
            return sb.toString();
        } catch (Throwable t) {
            return "err:" + t;
        }
    }


    // 10. SubCommand registrado via classe separada em @CommandInfo(subcommands = ...)
    // Teste: /testcmd extra e /testcmd extra ping <vezes>
    @CommandInfo(
            id = "extra",
            aliases = {"ext"},
            description = "Subcomando modularizado em classe separada",
            permission = "xg7plugins.test.extra"
    )
    @AuditLog
    public static class ExternalSubCommand implements SubCommand {

        @Default
        public CommandState onExtraDefault(CommandActor actor) {
            actor.sendMessage("§d[SubCommand Externo] §fVocê acessou §e/testcmd extra§f!");
            return CommandState.FINE;
        }

        @SubcommandInfo(
                value = "ping [times]",
                description = "Testa subcomando dentro de SubCommand externo"
        )
        public CommandState onPing(CommandActor actor, int times) {
            int count = (times <= 0) ? 1 : times;
            actor.sendMessage("§d[SubCommand Externo] §fPong x" + count + "!");
            return CommandState.FINE;
        }
    }

    // 11. Teste de @Confirm
    // Teste:
    //   /testcmd confirm          -> pede confirmação e injeta /confirm e /cancel
    //   /testcmd confirm confirm  -> executa a ação real
    //   /testcmd confirm cancel   -> cancela a ação pendente
    @Confirm
    @SubcommandInfo(
            value = "confirm",
            description = "Testa o sistema de @Confirm com subcomandos automáticos"
    )
    @OnlyPlayer
    public ConfirmState onConfirm(CommandActor actor) {
        return ConfirmState.of(
                "testcmd.confirm",
                Time.seconds(10),
                "§e[Confirm] §fDigite §b/testcmd confirm confirm §fpara confirmar ou §b/testcmd confirm cancel §fpara cancelar.",
                "§c[Confirm] §fTempo esgotado.",
                () -> actor.sendMessage("§a[Confirm] §fAção confirmada e executada com sucesso!"),
                () -> actor.sendMessage("§c[Confirm] §fAção cancelada.")
        );
    }

    // 12. Teste de @Warmup
    // Teste:
    //   /testcmd warmup -> aguarda 5s sem se mover/tomar dano
    //   Mova-se ou tome dano durante os 5s para testar o BukkitWarmupListener
    @Warmup
    @SubcommandInfo(
            value = "warmup",
            description = "Testa o sistema de @Warmup (cancela se mover ou tomar dano)"
    )
    public WarmupState onWarmup(CommandActor actor) {
        AtomicInteger remaining = new AtomicInteger(5);

        return WarmupState.of(
                "testcmd.warmup",
                Time.seconds(5),
                Time.seconds(1),
                "§e[Warmup] §fFique parado por §b5s§f...",
                "§c[Warmup] §fCancelado porque você se moveu, tomou dano ou saiu!",
                true,
                true,
                () -> actor.asPlayer().sendActionBar(Text.format("§7[Warmup] §fFaltam §b" + remaining.getAndDecrement() + "s§f...")),
                () -> actor.sendMessage(Text.format("§a[Warmup] §fConcluído com sucesso!")),
                () -> actor.sendMessage(Text.format("§c[Warmup] §fCallback onCancel disparado."))
        );
    }

    // 13. Teste de @Cooldown
    // Teste:
    //   /testcmd cooldown -> executa na 1ª vez e bloqueia pelos próximos 10s
    @Cooldown(value = "testcmd.cooldown", duration = "10s")
    @SubcommandInfo(
            value = "cooldown",
            description = "Testa @Cooldown (CooldownCondition + CooldownProcessor)"
    )
    public CommandState onCooldown(CommandActor actor) {
        actor.sendMessage("§a[Cooldown] §fComando executado! Tente novamente em §b10s§f.");
        return CommandState.FINE;
    }

    // 14. Teste de Cache (put, get, has, remove, clear)
    // Teste:
    //   /testcmd cache put <key> <value>
    //   /testcmd cache get <key>
    //   /testcmd cache has <key>
    //   /testcmd cache remove <key>
    //   /testcmd cache clear
    @SubcommandInfo(
            value = "cache <action> [key] [value]",
            description = "Testa operações básicas e expiração do CacheModule"
    )
    public CommandState onCache(
            CommandActor actor,
            @Suggestions({"put", "get", "has", "remove", "clear"}) String action,
            String key,
            @Guloso String value
    ) {
        switch (StringCases.toLowerCase(action)) {
            case "put":
                if (key == null || value == null || value.isEmpty()) {
                    return CommandState.syntaxError("/testcmd cache put <key> <value>");
                }
                testCache.put(key, value);
                actor.sendMessage("§a[Cache] §fSalvo: §b" + key + " §7= §e" + value + " §7(expira em 10s)");
                return CommandState.FINE;

            case "get":
                if (key == null) {
                    return CommandState.syntaxError("/testcmd cache get <key>");
                }
                String result = testCache.get(key).join();
                if (result == null) {
                    actor.sendMessage("§c[Cache] §fChave §b" + key + " §fnão encontrada ou expirada.");
                } else {
                    actor.sendMessage("§a[Cache] §b" + key + " §7= §e" + result);
                }
                return CommandState.FINE;

            case "has":
                if (key == null) {
                    return CommandState.syntaxError("/testcmd cache has <key>");
                }
                actor.sendMessage("§e[Cache] §fContém §b" + key + "§f? " + (testCache.containsKey(key).join() ? "§aSIM" : "§cNÃO"));
                return CommandState.FINE;

            case "remove":
                if (key == null) {
                    return CommandState.syntaxError("/testcmd cache remove <key>");
                }
                testCache.remove(key);
                actor.sendMessage("§a[Cache] §fChave §b" + key + " §fremovida.");
                return CommandState.FINE;

            case "clear":
                testCache.clear();
                actor.sendMessage("§a[Cache] §fCache limpo!");
                return CommandState.FINE;

            default:
                return CommandState.syntaxError("/testcmd cache <put|get|has|remove|clear> [key] [value]");
        }
    }

}