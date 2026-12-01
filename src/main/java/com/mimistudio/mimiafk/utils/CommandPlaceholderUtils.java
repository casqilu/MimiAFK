package com.mimistudio.mimiafk.utils;

import org.bukkit.entity.Player;

public final class CommandPlaceholderUtils {

    private CommandPlaceholderUtils() {
    }

    public static String replacePlayerPlaceholders(String text, Player player) {
        if (text == null || player == null) {
            return text;
        }

        String replaced = text

                .replace("%player%", player.getName())
                .replace("<player>", player.getName())
                .replace("{player}", player.getName());
        return PlaceholderUtils.parse(player, replaced);
    }
}
