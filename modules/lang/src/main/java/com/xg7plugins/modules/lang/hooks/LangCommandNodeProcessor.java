package com.xg7plugins.modules.lang.hooks;

import com.xg7plugins.api.command.node.CommandNode;
import com.xg7plugins.api.command.node.CommandNodeProcessor;
import com.xg7plugins.api.plugin.CorePlugin;
import com.xg7plugins.api.plugin.Plugin;
import com.xg7plugins.modules.lang.Lang;
import com.xg7plugins.modules.lang.LangManager;
import com.xg7plugins.modules.lang.LangModule;

import java.util.List;

public class LangCommandNodeProcessor implements CommandNodeProcessor {

    @Override
    public boolean process(Plugin plugin, CommandNode node) {
        if (plugin == null || node == null) return true;
        if (!CorePlugin.isInitialized()) return true;

        LangModule module = CorePlugin.get().getModule(LangModule.class).orElse(null);
        if (module == null) return true;
        LangManager manager = module.getManager();
        Lang lang = manager.getLang(plugin, manager.getMainLang());

        String base = "commands." + node.getCommandPath();

        String description = base + ".description";
        if (lang.has(description)) {
            node.setDescription(lang.get(description));
        }

        List<String> aliases = lang.getList(base + ".aliases");
        if (!aliases.isEmpty()) {
            node.addAliases(aliases);
            if (node.getParent() != null) {
                for (String alias : aliases) {
                    node.getParent().registerChildAlias(alias, node);
                }
            }
        }

        return true;
    }
}
