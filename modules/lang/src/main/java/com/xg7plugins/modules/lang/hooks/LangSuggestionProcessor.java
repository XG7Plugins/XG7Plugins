package com.xg7plugins.modules.lang.hooks;

import com.xg7plugins.api.actor.CommandActor;
import com.xg7plugins.api.command.argument.CommandArg;
import com.xg7plugins.api.command.completer.SuggestionProcessor;
import com.xg7plugins.api.command.node.CommandNode;
import com.xg7plugins.api.plugin.CorePlugin;
import com.xg7plugins.api.plugin.Plugin;
import com.xg7plugins.modules.lang.Lang;
import com.xg7plugins.modules.lang.LangManager;
import com.xg7plugins.modules.lang.LangModule;

import java.util.ArrayList;
import java.util.List;

public class LangSuggestionProcessor implements SuggestionProcessor {

    @Override
    public List<String> process(CommandActor actor, CommandNode node, CommandArg arg, List<String> suggestions) {
        if (suggestions == null || suggestions.isEmpty() || node == null) return suggestions;

        if (!CorePlugin.isInitialized()) return suggestions;

        Plugin plugin = node.getPlugin();
        if (plugin == null) return suggestions;

        LangModule module = CorePlugin.get().getModule(LangModule.class).orElse(null);
        if (module == null) return suggestions;
        LangManager manager = module.getManager();
        Lang lang = actor != null && actor.isPlayer()
                ? manager.getLangByPlayer(plugin, actor.asPlayer())
                : manager.getLang(plugin, manager.getMainLang());

        String argId = arg == null ? "" : arg.getId();
        String path = node.getCommandPath();

        List<String> translated = new ArrayList<>(suggestions.size());
        for (String suggestion : suggestions) {
            if (suggestion == null) {
                translated.add(null);
                continue;
            }

            String replacement = null;
            List<String> keys = new ArrayList<>();
            if (!argId.isEmpty()) {
                keys.add("commands." + path + ".suggestions." + argId + "." + suggestion);
                keys.add("suggestions." + path + "." + argId + "." + suggestion);
            }
            keys.add("suggestions." + path + "." + suggestion);
            keys.add("suggestions." + suggestion);

            for (String key : keys) {
                if (lang.has(key)) {
                    replacement = lang.get(key);
                    break;
                }
            }

            translated.add(replacement == null ? suggestion : replacement);
        }

        return translated;
    }
}
