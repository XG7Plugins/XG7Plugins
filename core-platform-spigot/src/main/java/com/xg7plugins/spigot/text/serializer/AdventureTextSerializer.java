package com.xg7plugins.spigot.text.serializer;

import com.xg7plugins.api.text.ColorParser;
import com.xg7plugins.api.text.serializer.TextSerializer;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;

public class AdventureTextSerializer implements TextSerializer {

    private final MiniMessage miniMessage = MiniMessage.miniMessage();

    @Override
    public String toLegacy(String text) {
        return LegacyComponentSerializer.legacySection().serialize(miniMessage.deserialize(ColorParser.normalize(text)));
    }

}
