package com.xg7plugins.modules.lang;

import com.xg7plugins.api.actor.CommandActor;
import com.xg7plugins.api.plugin.Plugin;
import com.xg7plugins.api.text.Text;
import com.xg7plugins.api.utils.Pair;

public class LangText extends Text {

    public LangText(String text) {
        super(text);
    }

    public static LangText fromLang(CommandActor actor, Plugin plugin, String path) {
        return fromLang(actor, plugin, path, true);
    }

    public static LangText fromLang(CommandActor actor, Plugin plugin, String path, boolean textForSender) {
        Lang lang = resolveLang(actor, plugin);
        String raw = lang.get(path);

        if (plugin != null && plugin.getPrefix() != null) {
            raw = raw.replace("%prefix%", plugin.getPrefix());
        }
        if (actor != null && actor.getName() != null) {
            raw = raw.replace("%player%", actor.getName());
        }

        LangText text = new LangText(raw);
        if (textForSender && actor != null) {
            text.processFor(plugin, actor);
        }
        return text;
    }

    @SafeVarargs
    public static LangText formatFromLang(CommandActor actor, Plugin plugin, String path, Pair<String, String>... replacements) {
        LangText text = fromLang(actor, plugin, path);
        text.replaceAll(replacements);
        return text;
    }

    public static void sendTextFromLang(CommandActor actor, Plugin plugin, String path) {
        fromLang(actor, plugin, path).send(plugin, actor);
    }

    @SafeVarargs
    public static void sendTextFromLang(CommandActor actor, Plugin plugin, String path, Pair<String, String>... replacements) {
        fromLang(actor, plugin, path).replaceAll(replacements).send(plugin, actor);
    }

    private static Lang resolveLang(CommandActor actor, Plugin plugin) {
        LangModule module = LangModule.get();
        LangManager manager = module.getManager();

        if (actor != null && actor.isPlayer()) {
            return manager.getLangByPlayer(plugin, actor.asPlayer());
        }
        return manager.getLang(plugin, manager.getMainLang());
    }
}
