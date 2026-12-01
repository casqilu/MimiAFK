package com.mimistudio.mimiafk.utils;

import me.clip.placeholderapi.PlaceholderAPI;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

public final class PlaceholderUtils {

    private PlaceholderUtils() {
    }

    public static String parse(Player player, String text) {
        if (player == null || text == null || Bukkit.getPluginManager().getPlugin("PlaceholderAPI") == null) {
            return text;
        }
        return PlaceholderAPI.setPlaceholders(player, text);
    }
}
