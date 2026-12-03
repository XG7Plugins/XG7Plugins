package com.xg7plugins.api.text.sender;

import lombok.AllArgsConstructor;
import lombok.Getter;

import java.util.*;

@AllArgsConstructor
@Getter
public class SenderTag {

    public static final SenderTag DEFAULT_TAG = new SenderTag("CHAT", null, "[CHAT] ");

    private final String name;
    private final String[] args;
    private final String raw;

    public String getArg(int index, String defaultValue) {
        if (args == null || index < 0 || index >= args.length) return defaultValue;
        return args[index];
    }

    public int getIntArg(int index, int defaultValue) {
        if (args == null || index < 0 || index >= args.length) return defaultValue;
        try {
            return Integer.parseInt(args[index]);
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    @Override
    public int hashCode() {
        return Objects.hash(name, Arrays.hashCode(args), raw);
    }
}