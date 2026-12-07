package com.xg7plugins.api.text;

import lombok.Setter;

import java.util.Map;
import java.util.function.BiFunction;

public class TextWidthCalculator {

    @Setter
    private static BiFunction<Character, Boolean,  Integer> charSizeFunction = (c, isBold) -> {
        String[] chars = new String[]{
                "~@", //7px bold -> 8px
                "1234567890ABCDEFGHJKLMNOPQRSTUVWXYZabcedjhmnopqrsuvxwyz/\\+=-_^?&%$#", //6px bold -> 7px
                "{}fk*\"<>()", //5px bold -> 6px
                "It[] ", //4px bold -> 5px
                "'l`", //3px bold -> 4px
                "!|:;,.i", //2px bold -> 3px
                "¨´" //1px bold -> 2px
        };
        for (int i = 0; i < chars.length; i++) {
            if (chars[i].contains(String.valueOf(c))) {
                return isBold && c != ' ' ? 8 - i : 7 - i;
            }
        }

        return 4;
    };

    /**
     * Enum representing different contexts where a text can be centralized,
     * with their corresponding pixel widths.
     */
    public enum PixelsSize {

        CHAT(157), // Chat message width
        MOTD(127), // Server MOTD width
        INV(75),   // Inventory name width
        BOOK_LINE(114); // Book line width

        private final int pixels;

        @Setter
        public static Map<PixelsSize, Integer> customPixelsSize;

        PixelsSize(int pixels) {
            this.pixels = pixels;
        }

        public int getPixels() {
            if (customPixelsSize != null && customPixelsSize.containsKey(this)) {
                return customPixelsSize.get(this);
            }
            return pixels;
        }

    }

      /**
     * Gets the pixel width of a character, accounting for bold formatting.
     * Characters are grouped by their width in pixels.
     *
     * @param c      The character to measure
     * @param isBold Whether the character is boldly formatted
     * @return The pixel width of the character
     */
    public static int getCharSize(char c, boolean isBold) {
        return charSizeFunction.apply(c, isBold);
    }

    //Text width in Minecraft pixels
    public static int getTextWidth(String text) {
        int textWidth = 0;
        boolean isBold = false;

        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);

            if (c == '§' || c == '&') {
                if (i + 1 >= text.length()) continue;
                char next = text.charAt(i + 1);

                if (next == 'x' && i + 13 < text.length()) {
                    i += 13;
                    continue;
                }

                if (next == '#' && i + 7 < text.length()) {
                    i += 7;
                    continue;
                }

                if (next == 'l' || next == 'L') {
                    isBold = true;
                } else if (next == 'r' || next == 'R') {
                    isBold = false;
                }

                i++;
                continue;
            }

            textWidth += TextWidthCalculator.getCharSize(c, isBold);
        }

        return textWidth;
    }

}
