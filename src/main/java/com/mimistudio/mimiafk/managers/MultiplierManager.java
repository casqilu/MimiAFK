package com.mimistudio.mimiafk.managers;

import com.mimistudio.mimiafk.MimiAFK;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.Map;

public class MultiplierManager {

    private final MimiAFK plugin;
    private final Map<String, Double> multipliers = new HashMap<>();

    public MultiplierManager(MimiAFK plugin) {
        this.plugin = plugin;
        loadMultipliers();
    }

    public void loadMultipliers() {
        multipliers.clear();
        ConfigurationSection section = plugin.getConfig().getConfigurationSection("multipliers");
        if (section == null) {
            return;
        }

        for (String key : section.getKeys(false)) {
            multipliers.put(key, section.getDouble(key, 1.0));
        }
    }

    public double getFinalVoidsMultiplier(Player player) {
        double multiplier = 1.0;
        for (Map.Entry<String, Double> entry : multipliers.entrySet()) {
            if (player.hasPermission("mimiafk.multiplier." + entry.getKey())) {
                multiplier = Math.max(multiplier, entry.getValue());
            }
        }
        return multiplier;
    }
}
