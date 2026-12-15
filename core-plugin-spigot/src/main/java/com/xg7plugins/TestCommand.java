package com.xg7plugins;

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
import com.xg7plugins.api.text.Text;
import com.xg7plugins.spigot.actor.BukkitCommandActor;

@CommandInfo(
        id = "testcmd",
        aliases = {"tc", "teste"},
        description = "Comando completo para validar todas as features da API",
        permission = "",
        subcommands = {TestCommand.ExternalSubCommand.class}
)
public class TestCommand implements Command {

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

    // 8. SubCommand registrado via classe separada em @CommandInfo(subcommands = ...)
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
}