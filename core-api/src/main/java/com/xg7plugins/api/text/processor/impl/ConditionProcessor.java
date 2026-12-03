package com.xg7plugins.api.text.processor.impl;

import com.xg7plugins.api.actor.CommandActor;
import com.xg7plugins.api.plugin.Plugin;
import com.xg7plugins.api.text.processor.TextProcessor;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ConditionProcessor implements TextProcessor {

    private static final Pattern CONDITION_PATTERN = Pattern.compile("\\?([A-Z_]+):\\s*([^?]+)\\?");

    @Override
    public int priority() {
        return Integer.MAX_VALUE;
    }

    @Override
    public String process(Plugin plugin, String text, CommandActor actor) {
        if (text == null || !text.contains("?")) return text;

        Matcher matcher = CONDITION_PATTERN.matcher(text);
        StringBuffer sb = new StringBuffer();

        while (matcher.find()) {
            String type = matcher.group(1);
            String expression = matcher.group(2).trim();

            if (!evaluate(type, expression, actor)) return "";

            matcher.appendReplacement(sb, "");
        }
        matcher.appendTail(sb);

        return sb.toString().trim();
    }

    private boolean evaluate(String type, String expr, CommandActor actor) {
        switch (type) {
            case "PERMISSION":
                return actor != null && actor.hasPermission(expr);
            case "NOT_PERMISSION":
                return actor == null || !actor.hasPermission(expr);
            case "IF":
                return Boolean.parseBoolean(expr) || expr.equalsIgnoreCase("yes") || expr.equals("1");
            case "EQUALS": {
                String[] parts = expr.split("==", 2);
                return parts.length == 2 && parts[0].trim().equals(parts[1].trim());
            }
            case "NOT_EQUALS": {
                String[] parts = expr.split("!=", 2);
                return parts.length == 2 && !parts[0].trim().equals(parts[1].trim());
            }
            case "CONTAINS": {
                String[] parts = expr.split("::", 2);
                return parts.length == 2 && parts[0].trim().contains(parts[1].trim());
            }
            default:
                return false;
        }
    }
}
