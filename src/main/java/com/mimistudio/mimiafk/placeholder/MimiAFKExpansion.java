package com.mimistudio.mimiafk.placeholder;

import com.mimistudio.mimiafk.MimiAFK;
import org.bukkit.Bukkit;

public class MimiAFKExpansion {

    public static void register(MimiAFK plugin) {
        if (Bukkit.getPluginManager().getPlugin("PlaceholderAPI") == null) {
            return;
        }

        try {

            new MimiAFKExpansionImpl(plugin).register();
            plugin.getLogger().info("PlaceholderAPI expansion registered successfully!");
        } catch (Exception e) {
            plugin.getLogger().warning("Could not register PlaceholderAPI expansion: " + e.getMessage());
        }
    }
}
