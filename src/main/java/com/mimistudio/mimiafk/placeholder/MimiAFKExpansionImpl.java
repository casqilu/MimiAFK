package com.mimistudio.mimiafk.placeholder;

import com.mimistudio.mimiafk.MimiAFK;
import com.mimistudio.mimiafk.data.LeaderboardEntry;
import com.mimistudio.mimiafk.data.Zone;
import com.mimistudio.mimiafk.utils.FormatUtils;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;

import java.util.List;
import java.util.Locale;

public class MimiAFKExpansionImpl extends PlaceholderExpansion {
    private final MimiAFK plugin;

    public MimiAFKExpansionImpl(MimiAFK plugin) {
        this.plugin = plugin;
    }

    @Override
    public String getIdentifier() {
        return "mimiafk";
    }

    @Override
    public String getAuthor() {
        return "mimistudio";
    }

    @Override
    public String getVersion() {
        return plugin.getDescription().getVersion();
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public String onRequest(OfflinePlayer offlinePlayer, String params) {
        if (offlinePlayer == null) return "0";

        double voids = plugin.getDatabaseManager().getVoids(offlinePlayer.getUniqueId());
        long totalAfkSeconds = plugin.getDatabaseManager().getAfkTimeSeconds(offlinePlayer.getUniqueId());
        long sessionAfkSeconds = plugin.getRewardManager().getCurrentSessionAfkMillis(offlinePlayer.getUniqueId()) / 1000L;
        String normalized = params.toLowerCase(Locale.ROOT);

        switch (normalized) {
            case "voids_raw":
                long longVoids = (long) Math.floor(voids);
                return Long.toString(longVoids);

            case "voids":
                return FormatUtils.formatAmount(voids);

            case "voids_decimal":

                return Double.toString(voids);

            case "afk_time":
                return FormatUtils.formatDurationSeconds(totalAfkSeconds);

            case "afk_time_raw":
            case "afk_time_seconds":
                return Long.toString(totalAfkSeconds);

            case "afk_session_time":
                return FormatUtils.formatDurationSeconds(sessionAfkSeconds);

            case "afk_session_raw":
            case "afk_session_seconds":
                return Long.toString(sessionAfkSeconds);

            case "current_zone":
                if (offlinePlayer.isOnline()) {
                    Zone zone = plugin.getZoneManager().getZoneAt(offlinePlayer.getPlayer().getLocation());
                    return zone != null ? zone.getName() : "none";
                }
                return "none";

            default:
                return handleTopPlaceholder(normalized);
        }
    }

    private String handleTopPlaceholder(String params) {
        if (!params.startsWith("top_")) {
            return null;
        }

        String[] parts = params.split("_");
        if (parts.length < 4) {
            return null;
        }

        String type = parts[1];
        int position;
        try {
            position = Integer.parseInt(parts[2]);
        } catch (NumberFormatException exception) {
            return null;
        }

        if (position <= 0) {
            return null;
        }

        String field = String.join("_", java.util.Arrays.copyOfRange(parts, 3, parts.length));
        List<LeaderboardEntry> leaderboard = switch (type) {
            case "voids" -> plugin.getDatabaseManager().getTopVoids(position);
            case "time", "afktime", "afk_time" -> plugin.getDatabaseManager().getTopAfkTime(position);
            default -> null;
        };

        if (leaderboard == null || leaderboard.size() < position) {
            return switch (field) {
                case "name" -> "Unknown";
                case "value", "formatted" -> "0";
                case "raw", "value_raw", "rawvalue" -> "0";
                default -> "";
            };
        }

        LeaderboardEntry entry = leaderboard.get(position - 1);
        String playerName = Bukkit.getOfflinePlayer(entry.uuid()).getName();
        if (playerName == null || playerName.isBlank()) {
            playerName = entry.uuid().toString();
        }

        if ("voids".equals(type)) {
            return switch (field) {
                case "name" -> playerName;
                case "raw", "value_raw", "rawvalue" -> Long.toString((long) Math.floor(entry.voids()));
                case "value", "formatted" -> FormatUtils.formatAmount(entry.voids());
                default -> null;
            };
        }

        return switch (field) {
            case "name" -> playerName;
            case "raw", "value_raw", "rawvalue" -> Long.toString(entry.afkTimeSeconds());
            case "value", "formatted" -> FormatUtils.formatDurationSeconds(entry.afkTimeSeconds());
            default -> null;
        };
    }
}
