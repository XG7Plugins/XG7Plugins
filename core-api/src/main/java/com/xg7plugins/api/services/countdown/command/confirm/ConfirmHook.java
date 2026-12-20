package com.xg7plugins.api.services.countdown.command.confirm;

import com.xg7plugins.api.utils.StringCases;
import com.xg7plugins.api.command.node.CommandMethod;
import com.xg7plugins.api.command.node.CommandNode;
import com.xg7plugins.api.command.node.CommandRegistrationHook;
import com.xg7plugins.api.plugin.Plugin;
import com.xg7plugins.api.utils.reflection.ReflectionMethod;
import lombok.*;

import java.util.Collections;
import java.util.List;

@RequiredArgsConstructor
public class ConfirmHook implements CommandRegistrationHook {

    private final ConfirmProcessor confirmProcessor;
    @Setter
    private ConfirmConfigs confirmConfigs = ConfirmConfigs.builder().build();

    @Override
    public void onRegister(Plugin plugin, CommandNode node, CommandMethod method) {
        Confirm confirm = method.getMethod().getAnnotation(Confirm.class);
        if (confirm == null) return;

        if (!confirm.autoGenerateMethods()) return;

        String confirmId = node.getCommandPath();

        if (!node.getChild(confirm.confirmSubcommand()).isPresent()) {
            CommandNode confirmNode = new CommandNode(
                    StringCases.toLowerCase(confirm.confirmSubcommand()), plugin,
                    confirmConfigs.confirmDescription,
                    node.getPermission(),
                    ConfirmActionHandler.getHolderClass());

            confirmNode.addAliases(confirmConfigs.confirmAliases);

            ReflectionMethod execMethod = ConfirmActionHandler.createMethod(plugin, confirmProcessor, confirmId, true);
            CommandMethod cm = new CommandMethod(ConfirmActionHandler.getHolderClass(), execMethod, "");
            confirmNode.addMethod(cm);

            node.addChild(confirmNode);
            for (String alias : confirmConfigs.confirmAliases) {
                node.registerChildAlias(alias, confirmNode);
            }
        }

        if (!node.getChild(confirm.cancelSubcommand()).isPresent()) {
            CommandNode cancelNode = new CommandNode(
                    StringCases.toLowerCase(confirm.cancelSubcommand()), plugin,
                    confirmConfigs.cancelDescription,
                    node.getPermission(),
                    ConfirmActionHandler.getHolderClass());

            cancelNode.addAliases(confirmConfigs.cancelAliases);

            ReflectionMethod execMethod = ConfirmActionHandler.createMethod(plugin, confirmProcessor, confirmId, false);
            CommandMethod cm = new CommandMethod(ConfirmActionHandler.getHolderClass(), execMethod, "");
            cancelNode.addMethod(cm);

            node.addChild(cancelNode);
            for (String alias : confirmConfigs.cancelAliases) {
                node.registerChildAlias(alias, cancelNode);
            }
        }
    }

    @Value
    @Builder
    static class ConfirmConfigs {
        @Builder.Default
        String confirmDescription = "Confirms the pending action";
        @Builder.Default
        String cancelDescription = "Cancels the pending action";
        @Builder.Default
        List<String> confirmAliases = Collections.emptyList();
        @Builder.Default
        List<String> cancelAliases = Collections.emptyList();
    }
}
