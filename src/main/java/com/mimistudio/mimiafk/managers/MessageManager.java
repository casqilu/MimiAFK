package com.mimistudio.mimiafk.managers;

import com.mimistudio.mimiafk.MimiAFK;
import com.mimistudio.mimiafk.utils.ColorUtils;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;

public class MessageManager {

    private final MimiAFK plugin;
    private FileConfiguration messages;

    public MessageManager(MimiAFK plugin) {
        this.plugin = plugin;
        loadMessages();
    }

    public void loadMessages() {
        File file = new File(plugin.getDataFolder(), "message.yml");
        if (!file.exists()) {
            plugin.saveResource("message.yml", false);
        }
        messages = YamlConfiguration.loadConfiguration(file);
    }

    public String getMessage(String path) {
        return getMessage(path, "");
    }

    public String getMessage(String path, String def) {
        return ColorUtils.color(getPrefix() + messages.getString(path, def));
    }

    public String getNoPrefixMessage(String path) {
        return getNoPrefixMessage(path, "");
    }

    public String getNoPrefixMessage(String path, String def) {
        return ColorUtils.color(messages.getString(path, def));
    }

    public String getPrefix() {
        return ColorUtils.color(messages.getString("prefix", "&6&lMimiAFK &8&l» &r"));
    }
}
