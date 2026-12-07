package com.xg7plugins.api.utils;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.ToString;

import java.util.*;
import java.util.function.BiConsumer;
import java.util.function.BiFunction;
import java.util.stream.Collectors;

/**
 * A generic pair class that holds two elements of different types.
 *
 * @param <F> The type of the first element
 * @param <S> The type of the second element
 */
@Data
@AllArgsConstructor
public class Pair<F, S> {

    /**
     * The first element in the pair
     */
    private F first;

    /**
     * The second element in the pair
     */
    private S second;

    /**
     * Creates a new Pair instance with the given elements
     *
     * @param first  The first element
     * @param second The second element
     * @param <F>    The type of the first element
     * @param <S>    The type of the second element
     * @return A new Pair containing the provided elements
     */
    public static <F, S> Pair<F, S> of(F first, S second) {
        return new Pair<>(first, second);
    }

    public static <F, S> Pair<F, S> fromEntry(Map.Entry<F, S> entry) {
        return new Pair<>(entry.getKey(), entry.getValue());
    }

    public static <F, S> List<Pair<F, S>> getListFromEntrySet(Set<? extends Map.Entry<F, S>> entries) {
        return entries.stream().map(Pair::fromEntry).collect(Collectors.toList());
    }

    public static <F, S> Map<F, S> toMap(Pair<F, S>... pairs) {
        if (pairs == null || pairs.length == 0) return Collections.emptyMap();
        Map<F, S> map = new LinkedHashMap<>();
        for (Pair<F, S> pair : pairs) {
            map.put(pair.getFirst(), pair.getSecond());
        }
        return Collections.unmodifiableMap(map);
    }

    /**
     * Applies a consumer function to both elements of the pair
     *
     * @param consumer The consumer function to apply
     */
    public void apply(BiConsumer<F, S> consumer) {
        consumer.accept(first, second);
    }

    public <R> R map(BiFunction<F, S, R> mapper) {
        return mapper.apply(first, second);
    }
}