package com.xg7plugins.modules.lang;

import com.xg7plugins.api.actor.CommandActor;
import com.xg7plugins.api.plugin.CorePlugin;
import com.xg7plugins.api.plugin.Plugin;
import com.xg7plugins.api.text.Text;
import com.xg7plugins.api.text.processor.TextProcessor;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class LangTextProcessor implements TextProcessor {

    private static final Pattern LANG_PATTERN = Pattern.compile("lang:\\[([A-Za-z0-9._-]+)]");

    @Override
    public int priority() {
        return 10;
    }

    @Override
    public String process(Plugin plugin, String text, CommandActor actor) {
        if (text == null || text.isEmpty()) return text;
        if (!text.contains("lang:[") && !text.contains("%prefix%")) return text;
        if (!CorePlugin.isInitialized()) return text;

        LangModule module = CorePlugin.get().getModule(LangModule.class).orElse(null);
        if (module == null) return text;

        Plugin targetPlugin = plugin == null ? CorePlugin.get().getHost() : plugin;
        LangManager manager = module.getManager();

        Lang lang = actor != null && actor.isPlayer()
                ? manager.getLangByPlayer(targetPlugin, actor.asPlayer())
                : manager.getLang(targetPlugin, manager.getMainLang());

        String result = text;
        if (result.contains("%prefix%")) {
            String prefix = targetPlugin == null ? "" : targetPlugin.getPrefix();
            result = result.replace("%prefix%", prefix == null ? "" : prefix);
        }

        if (!result.contains("lang:[")) return result;

        Matcher matcher = LANG_PATTERN.matcher(result);
        StringBuffer buffer = new StringBuffer();

        while (matcher.find()) {
            String path = matcher.group(1);
            matcher.appendReplacement(buffer, Matcher.quoteReplacement(lang.get(path)));
        }
        matcher.appendTail(buffer);

        return buffer.toString();
    }
}
