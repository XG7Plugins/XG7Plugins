package com.xg7plugins.api.command;

import com.xg7plugins.api.utils.StringCases;
import com.xg7plugins.api.actor.CommandActor;
import com.xg7plugins.api.command.annotation.*;
import com.xg7plugins.api.command.annotation.arguments.Guloso;
import com.xg7plugins.api.command.annotation.arguments.SuggestFrom;
import com.xg7plugins.api.command.annotation.arguments.Suggestions;
import com.xg7plugins.api.command.audit.CommandAuditEntry;
import com.xg7plugins.api.command.audit.CommandAuditLog;
import com.xg7plugins.api.command.help.HelpSender;
import com.xg7plugins.api.command.node.CommandNode;
import com.xg7plugins.api.plugin.CorePlugin;
import com.xg7plugins.api.plugin.Plugin;
import com.xg7plugins.api.plugin.ReloadCause;
import com.xg7plugins.api.text.Text;
import lombok.RequiredArgsConstructor;

import java.util.List;

@RequiredArgsConstructor
public class MainCommand implements Command {

    protected final Plugin plugin;

    @Default
    public CommandState onDefault(CommandActor actor) {
        return onHelp(actor, "");
    }

    @SubcommandInfo("help [query]")
    public CommandState onHelp(CommandActor actor, @Guloso String query) {
        HelpSender helpSender = plugin.getCommandManager().getHelpSender();
        if (helpSender == null) {
            return CommandState.FINE;
        }

        CommandNode rootNode = plugin.getCommandManager().getRootCommands().get(StringCases.toLowerCase(plugin.getMetadata().mainCommandName()));
        return helpSender.sendHelp(actor, rootNode, query);
    }

    @SubcommandInfo(value = "reload [cause]")
    public CommandState onReload(CommandActor actor, @SuggestFrom("reload_causes") String rawCause) {
        if (!actor.hasPermission(StringCases.toLowerCase(CorePlugin.get().getHost().id()) + ".command.reload") || !actor.hasPermission(StringCases.toLowerCase(plugin.id()) + ".command.reload")) {
            return CommandState.NO_PERMISSION;
        }

        ReloadCause cause = (rawCause == null || rawCause.isEmpty()) ? ReloadCause.ALL : ReloadCause.of(plugin, rawCause);

        if (cause == null) {
            return CommandState.error("unknown-reload-cause");
        }

        CorePlugin.get().reloadPlugin(plugin, cause);
        Text.send(plugin, actor, "&aPlugin reloaded!");
        return CommandState.FINE;
    }

    @SubcommandInfo(value = "audit [action]", description = "Shows or toggles the command audit log")
    public CommandState onAudit(CommandActor actor, @Suggestions({"on", "off", "clear"}) String action) {
        if (!actor.hasPermission(StringCases.toLowerCase(plugin.id()) + ".command.audit")) {
            return CommandState.NO_PERMISSION;
        }

        CommandAuditLog auditLog = plugin.getCommandManager().getAuditLog();

        if (action != null && !action.isEmpty()) {
            switch (StringCases.toLowerCase(action)) {
                case "on":
                case "enable":
                    auditLog.setEnabled(true);
                    actor.sendMessage("§a[Audit] §fAudit log §eenabled§f.");
                    return CommandState.FINE;
                case "off":
                case "disable":
                    auditLog.setEnabled(false);
                    actor.sendMessage("§a[Audit] §fAudit log §edisabled§f.");
                    return CommandState.FINE;
                case "clear":
                    auditLog.clear();
                    actor.sendMessage("§a[Audit] §fAudit log §ecleared§f.");
                    return CommandState.FINE;
                default:
                    return CommandState.syntaxError(
                            "/" + plugin.getMetadata().mainCommandName() + " audit [on|off|clear]");
            }
        }

        List<CommandAuditEntry> entries = auditLog.getEntries();
        if (entries.isEmpty()) {
            actor.sendMessage("§7[Audit] §fNo entries recorded.");
            return CommandState.FINE;
        }

        actor.sendMessage("§8--- §7Audit §8(§b" + entries.size() + "§8/§b" + auditLog.getMaxEntries() + "§8)");
        for (int i = entries.size() - 1; i >= 0; i--) {
            actor.sendMessage(entries.get(i).format());
        }
        return CommandState.FINE;
    }
}