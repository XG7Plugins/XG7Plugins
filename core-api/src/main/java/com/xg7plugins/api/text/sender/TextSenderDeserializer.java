package com.xg7plugins.api.text.sender;

import com.xg7plugins.api.utils.StringCases;
import com.xg7plugins.api.plugin.CorePlugin;
import com.xg7plugins.api.text.TextProvider;
import com.xg7plugins.api.utils.Pair;
import com.xg7plugins.api.utils.PluginLogger;
import lombok.AllArgsConstructor;
import lombok.Setter;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

@AllArgsConstructor
public class TextSenderDeserializer {

    private static final Pattern SENDER_TAG_PATTERN = Pattern.compile("\\[([A-Za-z0-9]+)(?::(.*?))?] ");

    //It's for logging warnings
    @Setter
    private static volatile PluginLogger logger;

    public static Pair<SenderTag, String> extractSenderTag(String text) {
        Matcher senderMatcher = SENDER_TAG_PATTERN.matcher(text);
        if (!senderMatcher.find()) return Pair.of(SenderTag.DEFAULT_TAG, text);

        try {

            String raw = senderMatcher.group();
            String name = StringCases.toUpperCase(senderMatcher.group(1));
            String argsGroup = senderMatcher.group(2);
            String[] args = argsGroup == null ? null : argsGroup.split(":");

            if (!CorePlugin.isInitialized()) {
                return Pair.of(SenderTag.DEFAULT_TAG, text);
            }

            TextProvider textProvider = CorePlugin.get().getPlatform().getTextProvider();
            if (!textProvider.containsSender(name)) {
                return Pair.of(SenderTag.DEFAULT_TAG, text);
            }

            SenderTag tag = new SenderTag(name, args, raw);

            return Pair.of(tag, text.replaceFirst(SENDER_TAG_PATTERN.pattern(), "")) ;
        } catch (Exception e) {
            if (logger != null) {
                logger.warn("text", "Failed to parse sender tag in text: " + text + ". Error: " + e.getMessage());
            }
            return Pair.of(SenderTag.DEFAULT_TAG, text);
        }
    }


}