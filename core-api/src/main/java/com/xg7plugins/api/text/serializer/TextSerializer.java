package com.xg7plugins.api.text.serializer;

import com.xg7plugins.api.text.ColorParser;

public interface TextSerializer {

    String toLegacy(String text);
    default String strip(String text) {
        return ColorParser.strip(text);
    }

}
