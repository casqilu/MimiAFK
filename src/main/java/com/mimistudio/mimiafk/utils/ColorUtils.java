package com.mimistudio.mimiafk.utils;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ColorUtils {

    private static final Pattern HEX_PATTERN = Pattern.compile("&?#([A-Fa-f0-9]{6})");
    private static final String COLOR_CODES = "0123456789AaBbCcDdEeFfKkLlMmNnOoRrXx";

    public static String color(String text) {
        if (text == null) return "";
        Matcher matcher = HEX_PATTERN.matcher(text);
        StringBuilder builder = new StringBuilder();

        while (matcher.find()) {
            String hex = matcher.group(1);
            StringBuilder replacement = new StringBuilder("\u00A7x");
            for (int i = 0; i < hex.length(); i++) {
                replacement.append('\u00A7').append(hex.charAt(i));
            }
            matcher.appendReplacement(builder, Matcher.quoteReplacement(replacement.toString()));
        }

        matcher.appendTail(builder);
        return translateAlternateColorCodes('&', builder.toString());
    }

    public static String legacyToString(String text) {
        if (text == null) return "";
        return translateAlternateColorCodes('&', text);
    }

    private static String translateAlternateColorCodes(char altColorChar, String text) {
        char[] chars = text.toCharArray();
        for (int i = 0; i < chars.length - 1; i++) {
            if (chars[i] == altColorChar && COLOR_CODES.indexOf(chars[i + 1]) > -1) {
                chars[i] = '\u00A7';
                chars[i + 1] = Character.toLowerCase(chars[i + 1]);
            }
        }
        return new String(chars);
    }
}
