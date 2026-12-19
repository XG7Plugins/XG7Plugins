package com.xg7plugins.api.text;

import com.xg7plugins.api.utils.StringCases;
import com.xg7plugins.api.platform.Platform;
import com.xg7plugins.api.text.processor.TextProcessor;
import com.xg7plugins.api.text.sender.SenderTag;
import com.xg7plugins.api.text.sender.TextSender;
import com.xg7plugins.api.text.serializer.TextSerializer;
import lombok.Getter;
import lombok.RequiredArgsConstructor;
import lombok.Setter;

import java.util.*;

@RequiredArgsConstructor
@Getter
public class TextProvider {

    @Setter
    private TextSerializer serializer;
    private final Map<String, TextSender> textSenders = new HashMap<>();
    private final List<TextProcessor> textProcessors = new ArrayList<>();

    private final Platform platform;

    public void registerSender(TextSender sender) {
        textSenders.put(StringCases.toUpperCase(sender.getID()), sender);
    }
    public TextSender getSender(String name) {
        return textSenders.get(name);
    }
    public boolean containsSender(String name) {
        return textSenders.containsKey(name);
    }
    public boolean isAValidTag(SenderTag tag) {
        return containsSender(tag.getName());
    }

    public void registerProcessor(TextProcessor processor) {
        textProcessors.add(processor);
        textProcessors.sort(Comparator.comparingInt(TextProcessor::priority));
    }

    public void unregisterProcessor(TextProcessor processor) {
        textProcessors.remove(processor);
    }
}
