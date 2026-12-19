package com.xg7plugins.api.utils;

import java.util.Locale;
import java.util.regex.Pattern;

public final class StringCases {

    private static final Pattern LOWER_UPPER_BOUNDARY = Pattern.compile("([a-z0-9])([A-Z])");
    private static final Pattern ACRONYM_BOUNDARY = Pattern.compile("([A-Z]+)([A-Z][a-z])");

    private StringCases() {
    }

    public static String toLowerCase(String value) {
        return value == null ? null : value.toLowerCase(Locale.ROOT);
    }

    public static String toUpperCase(String value) {
        return value == null ? null : value.toUpperCase(Locale.ROOT);
    }

    public static String toKebabCase(String value) {
        String snake = toSnakeCase(value);
        return snake == null ? null : snake.replace('_', '-');
    }

    public static String toSnakeCase(String value) {
        if (value == null || value.isEmpty()) return value;
        String result = ACRONYM_BOUNDARY.matcher(value).replaceAll("$1_$2");
        result = LOWER_UPPER_BOUNDARY.matcher(result).replaceAll("$1_$2");
        return toLowerCase(result);
    }
}
