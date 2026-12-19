package com.xg7plugins.api.utils;

import java.util.*;
import java.util.function.Function;
import java.util.function.Predicate;

import lombok.Getter;

/**
 * An enum that provides parsing functionality for converting strings into various data types.
 * Each enum constant represents a specific type conversion operation.
 */

@Getter
public enum Parser {
    INTEGER(Integer::parseInt, Integer.class, int.class),
    STRING(s -> s, String.class),
    BOOLEAN(s -> s.trim().equalsIgnoreCase("true") || Parser.isExtraTrue(s), Boolean.class, boolean.class),
    LONG(Long::parseLong, Long.class, long.class),
    DOUBLE(Double::parseDouble, Double.class, double.class),
    FLOAT(Float::parseFloat, Float.class, float.class),
    SHORT(Short::parseShort, Short.class, short.class),
    BYTE(Byte::parseByte, Byte.class, byte.class),
    UUID(java.util.UUID::fromString, java.util.UUID.class),
    CHAR(s -> s.charAt(0), Character.class, char.class);

    private final Function<String, ?> converter;
    private final Set<Class<?>> classes;

    private static volatile Predicate<String> extraTrue = s -> false;

    Parser(Function<String, ?> converter, Class<?>... classes) {
        this.converter = converter;
        this.classes = new HashSet<>();
        this.classes.addAll(Arrays.asList(classes));
    }

    /**
     * Converts a string value to the target type using the associated converter function.
     *
     * @param <T>   The target type to convert to
     * @param value The string value to convert
     * @return The converted value of type T
     */
    public <T> T convert(String value) {
        if (value == null) return null;
        return (T) converter.apply(value);
    }

    /**
     * Retrieves the Parser enum constant corresponding to the specified class type.
     *
     * @param <T>  The target type
     * @param type The class type to get the parser for
     * @return The corresponding Parser enum constant, or null if not found
     */
    public static <T> Parser getParserOf(Class<T> type) {

        try {
            return Parser.valueOf(StringCases.toUpperCase(type.getSimpleName()));
        } catch (Exception parseException) {
            throw new RuntimeException(parseException);
        }
    }

    public static void setExtraTrue(Predicate<String> predicate) {
        extraTrue = predicate == null ? s -> false : predicate;
    }

    private static boolean isExtraTrue(String s) {
        return extraTrue.test(s);
    }

    public boolean isBoolean() {
        return this == Parser.BOOLEAN;
    }

    public boolean isNumber() {
        return this == Parser.INTEGER || this == Parser.LONG ||  this == Parser.DOUBLE || this == Parser.FLOAT ||  this == Parser.SHORT;
    }

}