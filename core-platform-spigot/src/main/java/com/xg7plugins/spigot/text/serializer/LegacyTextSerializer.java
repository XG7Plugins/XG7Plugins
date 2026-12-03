package com.xg7plugins.spigot.text.serializer;

import com.xg7plugins.api.text.ColorParser;
import com.xg7plugins.api.text.serializer.TextSerializer;

public class LegacyTextSerializer implements TextSerializer {

    @Override
    public String toLegacy(String text) {
        //TODO: Version check for hex support
        boolean supportHex = true;
        return ColorParser.toLegacySection(text, supportHex);
    }

}
