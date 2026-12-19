package com.xg7plugins.api.text;

import com.xg7plugins.api.utils.StringCases;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class ColorParser {

    private static final Pattern HEX_PATTERN = Pattern.compile("[&§]#([A-Fa-f0-9]{6})");
    private static final Pattern BUKKIT_HEX_PATTERN = Pattern.compile("(?i)[&§]x([&§][0-9a-f]){6}");
    private static final Pattern AMPERSAND_CODE = Pattern.compile("&([0-9a-fk-orA-FK-OR])");
    private static final Pattern MINIMESSAGE_TAG_PATTERN = Pattern.compile("<(/?)([a-zA-Z0-9_#-]+)(?::([^>]*))?>");

    private static final Pattern STRIP_BUKKIT_HEX_PATTERN = Pattern.compile("(?i)[&§]x([&§][0-9a-f]){6}");
    private static final Pattern STRIP_HEX_PATTERN = Pattern.compile("(?i)[&§]#[0-9a-f]{6}");
    private static final Pattern STRIP_LEGACY_PATTERN = Pattern.compile("(?i)[&§][0-9a-fk-or]");
    private static final Pattern STRIP_MINIMESSAGE_PATTERN = Pattern.compile("</?[a-zA-Z0-9_#:-]+(?:\\s[^>]*)?>");

    private static final Map<String, String> TAG_TO_LEGACY;
    private static final int[][] LEGACY_RGB = {
            {0x00, 0x00, 0x00, '0'}, // black
            {0x00, 0x00, 0xAA, '1'}, // dark_blue
            {0x00, 0xAA, 0x00, '2'}, // dark_green
            {0x00, 0xAA, 0xAA, '3'}, // dark_aqua
            {0xAA, 0x00, 0x00, '4'}, // dark_red
            {0xAA, 0x00, 0xAA, '5'}, // dark_purple
            {0xFF, 0xAA, 0x00, '6'}, // gold
            {0xAA, 0xAA, 0xAA, '7'}, // gray
            {0x55, 0x55, 0x55, '8'}, // dark_gray
            {0x55, 0x55, 0xFF, '9'}, // blue
            {0x55, 0xFF, 0x55, 'a'}, // green
            {0x55, 0xFF, 0xFF, 'b'}, // aqua
            {0xFF, 0x55, 0x55, 'c'}, // red
            {0xFF, 0x55, 0xFF, 'd'}, // light_purple
            {0xFF, 0xFF, 0x55, 'e'}, // yellow
            {0xFF, 0xFF, 0xFF, 'f'}  // white
    };

    static {
        Map<String, String> map = new HashMap<>();
        map.put("black", "§0");
        map.put("dark_blue", "§1");
        map.put("dark_green", "§2");
        map.put("dark_aqua", "§3");
        map.put("dark_red", "§4");
        map.put("dark_purple", "§5");
        map.put("gold", "§6");
        map.put("gray", "§7");
        map.put("grey", "§7");
        map.put("dark_gray", "§8");
        map.put("dark_grey", "§8");
        map.put("blue", "§9");
        map.put("green", "§a");
        map.put("aqua", "§b");
        map.put("red", "§c");
        map.put("light_purple", "§d");
        map.put("yellow", "§e");
        map.put("white", "§f");
        map.put("obfuscated", "§k");
        map.put("obf", "§k");
        map.put("bold", "§l");
        map.put("b", "§l");
        map.put("strikethrough", "§m");
        map.put("st", "§m");
        map.put("underlined", "§n");
        map.put("u", "§n");
        map.put("italic", "§o");
        map.put("em", "§o");
        map.put("i", "§o");
        map.put("reset", "§r");
        map.put("r", "§r");
        TAG_TO_LEGACY = Collections.unmodifiableMap(map);
    }

    public static String normalize(String message) {
        if (message == null || message.isEmpty()) return "";

        Matcher bukkitHex = BUKKIT_HEX_PATTERN.matcher(message);
        StringBuffer sb = new StringBuffer(message.length());
        while (bukkitHex.find()) {
            String raw = bukkitHex.group().replaceAll("[&§xX]", "");
            bukkitHex.appendReplacement(sb, "<#" + raw + ">");
        }
        bukkitHex.appendTail(sb);

        return parseAdventure(sb.toString());
    }

    public static String toLegacySection(String message, boolean supportHex) {
        if (message == null || message.isEmpty()) return "";

        String normalized = normalize(message);

        Matcher matcher = MINIMESSAGE_TAG_PATTERN.matcher(normalized);
        StringBuffer sb = new StringBuffer(normalized.length());

        while (matcher.find()) {
            boolean isClosing = "/".equals(matcher.group(1));
            String tagName = StringCases.toLowerCase(matcher.group(2));
            String arg = matcher.group(3);

            String replacement = resolveTagToLegacy(isClosing, tagName, arg, supportHex);
            if (replacement != null) {
                matcher.appendReplacement(sb, Matcher.quoteReplacement(replacement));
            } else {
                matcher.appendReplacement(sb, Matcher.quoteReplacement(matcher.group(0)));
            }
        }
        matcher.appendTail(sb);

        return sb.toString().replace("\\<", "<").replace("\\>", ">");
    }

    private static String resolveTagToLegacy(boolean isClosing, String tagName, String arg, boolean supportHex) {
        if (isClosing) {
            if (TAG_TO_LEGACY.containsKey(tagName) || tagName.startsWith("#") || tagName.equals("color") || tagName.equals("gradient")) {
                return "§r";
            }
            return null;
        }

        if (tagName.startsWith("#") && tagName.length() == 7) {
            return formatHex(tagName.substring(1), supportHex);
        }

        if ((tagName.equals("color") || tagName.equals("colour") || tagName.equals("c")) && arg != null) {
            if (arg.startsWith("#") && arg.length() == 7) {
                return formatHex(arg.substring(1), supportHex);
            }
            return TAG_TO_LEGACY.get(StringCases.toLowerCase(arg));
        }

        if (tagName.equals("gradient") && arg != null) {
            String firstColor = StringCases.toLowerCase(arg.split(":")[0]);
            if (firstColor.startsWith("#") && firstColor.length() == 7) {
                return formatHex(firstColor.substring(1), supportHex);
            }
            return TAG_TO_LEGACY.get(firstColor);
        }

        return TAG_TO_LEGACY.get(tagName);
    }

    private static String formatHex(String hex, boolean supportHex) {
        try {
            int rgb = Integer.parseInt(hex, 16);
            if (supportHex) {
                StringBuilder sb = new StringBuilder("§x");
                for (char c : hex.toCharArray()) {
                    sb.append('§').append(c);
                }
                return sb.toString();
            }
            return "§" + findNearestLegacyChar((rgb >> 16) & 0xFF, (rgb >> 8) & 0xFF, rgb & 0xFF);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static char findNearestLegacyChar(int r, int g, int b) {
        char bestChar = 'f';
        int minDistance = Integer.MAX_VALUE;

        for (int[] entry : LEGACY_RGB) {
            int dr = r - entry[0];
            int dg = g - entry[1];
            int db = b - entry[2];
            int distance = dr * dr + dg * dg + db * db;
            if (distance < minDistance) {
                minDistance = distance;
                bestChar = (char) entry[3];
            }
        }
        return bestChar;
    }

    public static String parseLegacy(String message) {
        if (message == null || message.isEmpty()) return "";

        Matcher hexMatcher = HEX_PATTERN.matcher(message);
        StringBuffer sb = new StringBuffer(message.length() + 16);
        while (hexMatcher.find()) {
            String hex = hexMatcher.group(1);
            StringBuilder replacement = new StringBuilder("§x");
            for (char c : hex.toCharArray()) {
                replacement.append('§').append(c);
            }
            hexMatcher.appendReplacement(sb, replacement.toString());
        }
        hexMatcher.appendTail(sb);

        return normalizeAmpersand(sb.toString());
    }

    public static String parseAdventure(String message) {
        if (message == null || message.isEmpty()) return "";

        String result = HEX_PATTERN.matcher(message).replaceAll("<#$1>");
        result = normalizeAmpersand(result);

        return result
                .replace("§0", "<black>")
                .replace("§1", "<dark_blue>")
                .replace("§2", "<dark_green>")
                .replace("§3", "<dark_aqua>")
                .replace("§4", "<dark_red>")
                .replace("§5", "<dark_purple>")
                .replace("§6", "<gold>")
                .replace("§7", "<gray>")
                .replace("§8", "<dark_gray>")
                .replace("§9", "<blue>")
                .replace("§a", "<green>")
                .replace("§b", "<aqua>")
                .replace("§c", "<red>")
                .replace("§d", "<light_purple>")
                .replace("§e", "<yellow>")
                .replace("§f", "<white>")
                .replace("§k", "<obfuscated>")
                .replace("§l", "<bold>")
                .replace("§n", "<underlined>")
                .replace("§o", "<italic>")
                .replace("§m", "<strikethrough>")
                .replace("§r", "<reset>");
    }

    public static String parseAnsi(String message) {
        if (message == null || message.isEmpty()) return "";

        String normalized = normalizeAmpersand(message);

        return normalized
                .replace("§0", "\u001B[30m")
                .replace("§1", "\u001B[34m")
                .replace("§2", "\u001B[32m")
                .replace("§3", "\u001B[36m")
                .replace("§4", "\u001B[31m")
                .replace("§5", "\u001B[35m")
                .replace("§6", "\u001B[33m")
                .replace("§7", "\u001B[37m")
                .replace("§8", "\u001B[90m")
                .replace("§9", "\u001B[94m")
                .replace("§a", "\u001B[92m")
                .replace("§b", "\u001B[96m")
                .replace("§c", "\u001B[91m")
                .replace("§d", "\u001B[95m")
                .replace("§e", "\u001B[93m")
                .replace("§f", "\u001B[97m")
                .replace("§l", "\u001B[1m")
                .replace("§n", "\u001B[4m")
                .replace("§o", "\u001B[3m")
                .replace("§m", "\u001B[9m")
                .replace("§r", "\u001B[0m")
                + "\u001B[0m";
    }

    public static String strip(String text) {
        if (text == null || text.isEmpty()) return "";

        String result = STRIP_BUKKIT_HEX_PATTERN.matcher(text).replaceAll("");
        result = STRIP_HEX_PATTERN.matcher(result).replaceAll("");
        result = STRIP_LEGACY_PATTERN.matcher(result).replaceAll("");
        result = STRIP_MINIMESSAGE_PATTERN.matcher(result).replaceAll("");

        return result.replace("\\<", "<").replace("\\>", ">");
    }

    private static String normalizeAmpersand(String input) {
        Matcher matcher = AMPERSAND_CODE.matcher(input);
        StringBuffer sb = new StringBuffer(input.length());
        while (matcher.find()) {
            matcher.appendReplacement(sb, "§" + StringCases.toLowerCase(matcher.group(1)));
        }
        matcher.appendTail(sb);
        return sb.toString();
    }
}