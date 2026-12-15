package com.xg7plugins.api.text.processor.impl;

import com.xg7plugins.api.actor.CommandActor;
import com.xg7plugins.api.command.CommandMessageProvider;
import com.xg7plugins.api.plugin.Plugin;
import com.xg7plugins.api.text.processor.TextProcessor;
import lombok.Setter;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class CommandTextProcessor implements TextProcessor {

    private static final Pattern COMMAND_TOKEN_PATTERN = Pattern.compile("\\[\\[cmd:([^|\\]]+)(?:\\|([^]]*))?]]");

    @Setter
    private static CommandMessageProvider provider = (plugin, actor, code) -> null;

    @Override
    public int priority() {
        return 0;
    }

    @Override
    public String process(Plugin plugin, String text, CommandActor actor) {
        if (text == null || !text.contains("[[cmd:")) {
            return text;
        }

        Matcher matcher = COMMAND_TOKEN_PATTERN.matcher(text);
        StringBuffer result = new StringBuffer();

        while (matcher.find()) {
            String code = matcher.group(1);
            String defaultMessage = matcher.group(2);

            String resolved = provider.resolve(plugin, actor, code);
            if (resolved == null || resolved.isEmpty()) {
                resolved = (defaultMessage != null && !defaultMessage.isEmpty()) ? defaultMessage : code;
            }


            matcher.appendReplacement(result, Matcher.quoteReplacement(resolved));
        }

        matcher.appendTail(result);
        return (plugin != null ? plugin.getPrefix() : "") + result;
    }
}
