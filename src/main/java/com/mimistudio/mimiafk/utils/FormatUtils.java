package com.mimistudio.mimiafk.utils;

import java.util.Locale;

public final class FormatUtils {

    private FormatUtils() {
    }

    public static String formatAmount(double amount) {
        if (Math.abs(amount - Math.rint(amount)) < 1.0E-9) {
            return String.format(Locale.US, "%.0f", amount);
        }

        String formatted = String.format(Locale.US, "%.2f", amount);
        return formatted.replaceAll("0+$", "").replaceAll("\\.$", "");
    }

    public static String formatDurationSeconds(long totalSeconds) {
        long days = totalSeconds / 86400;
        long hours = (totalSeconds % 86400) / 3600;
        long minutes = (totalSeconds % 3600) / 60;
        long seconds = totalSeconds % 60;

        if (days > 0) {
            return String.format("%dd %02dh %02dm %02ds", days, hours, minutes, seconds);
        }
        if (hours > 0) {
            return String.format("%dh %02dm %02ds", hours, minutes, seconds);
        }
        if (minutes > 0) {
            return String.format("%dm %02ds", minutes, seconds);
        }
        return String.format("%ds", seconds);
    }
}
