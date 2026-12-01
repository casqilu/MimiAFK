package com.mimistudio.mimiafk;

import com.mimistudio.mimiafk.commands.MainCommand;
import com.mimistudio.mimiafk.database.DatabaseManager;
import com.mimistudio.mimiafk.listeners.PlayerListener;
import com.mimistudio.mimiafk.managers.ZoneManager;
import com.mimistudio.mimiafk.managers.RewardManager;
import com.mimistudio.mimiafk.managers.SelectionManager;
import com.mimistudio.mimiafk.managers.ShopManager;
import com.mimistudio.mimiafk.managers.MultiplierManager;
import com.mimistudio.mimiafk.managers.MessageManager;
import com.mimistudio.mimiafk.managers.TopsMenuManager;
import com.mimistudio.mimiafk.placeholder.MimiAFKExpansion;
import org.bukkit.Bukkit;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;
import java.io.File;
import java.io.InputStream;
import java.io.InputStreamReader;
import org.bukkit.scheduler.BukkitRunnable;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;

public class MimiAFK extends JavaPlugin {

    private static MimiAFK instance;
    private DatabaseManager databaseManager;
    private ZoneManager zoneManager;
    private RewardManager rewardManager;
    private SelectionManager selectionManager;
    private ShopManager shopManager;
    private MultiplierManager multiplierManager;
    private MessageManager messageManager;
    private TopsMenuManager topsMenuManager;
    private NamespacedKey namespaceKey;
    private String latestVersion = null;

    @Override
    public void onEnable() {
        instance = this;
        namespaceKey = new NamespacedKey(this, "mimiafk");

        saveDefaultConfig();
        ensureMenuFile("shop.yml");
        File messageFile = new File(getDataFolder(), "message.yml");
        if (!messageFile.exists()) {
            saveResource("message.yml", false);
        }
        ensureMenuFile("tops.yml");
        updateBundledConfigurationDefaults();
        reloadConfig();

        messageManager = new MessageManager(this);
        databaseManager = new DatabaseManager(this);
        multiplierManager = new MultiplierManager(this);
        zoneManager = new ZoneManager(this);
        rewardManager = new RewardManager(this);
        selectionManager = new SelectionManager(this);
        shopManager = new ShopManager(this);
        topsMenuManager = new TopsMenuManager(this);

        if (Bukkit.getPluginManager().getPlugin("PlaceholderAPI") != null) {
            MimiAFKExpansion.register(this);
            getLogger().info("PlaceholderAPI support enabled!");
        }

        new MainCommand(this);

        Bukkit.getPluginManager().registerEvents(new PlayerListener(this), this);

        startAutoSave();

        if (getConfig().getBoolean("settings.update-checker", true)) {
            new com.mimistudio.mimiafk.utils.UpdateChecker(this, 137250).getVersion(version -> {
                if (!this.getDescription().getVersion().equalsIgnoreCase(version)) {
                    this.latestVersion = version;
                    getLogger().warning("==================================================");
                    getLogger().warning("MimiAFK: A new update is available!");
                    getLogger().warning("Current version: v" + this.getDescription().getVersion());
                    getLogger().warning("Latest version: v" + version);
                    getLogger().warning("Download it at: https://www.spigotmc.org/resources/mimiafk.137250/");
                    getLogger().warning("==================================================");
                } else {
                    getLogger().info("MimiAFK is up to date (v" + this.getDescription().getVersion() + ")!");
                }
            });
        }

        getLogger().info("MimiAFK has been enabled!");
    }

    @Override
    public void onDisable() {
        if (selectionManager != null) {
            selectionManager.cleanup();
        }
        if (databaseManager != null) {
            databaseManager.saveAll();
            databaseManager.close();
        }
        getLogger().info("MimiAFK has been disabled!");
    }

    private void startAutoSave() {
        long interval = getConfig().getLong("settings.auto-save-interval", 300) * 20;
        com.mimistudio.mimiafk.utils.SchedulerUtils.runAsyncTimer(this, () -> {
            if (databaseManager != null) {
                databaseManager.saveAll();
            }
        }, interval, interval);
    }

    private void ensureMenuFile(String fileName) {
        File menusFolder = new File(getDataFolder(), "menus");
        File menuFile = new File(menusFolder, fileName);
        File legacyFile = new File(getDataFolder(), fileName);

        if (!menuFile.exists() && legacyFile.exists()) {
            if (!menusFolder.exists() && !menusFolder.mkdirs()) {
                getLogger().warning("Could not create the menus folder.");
                return;
            }
            try {
                Files.move(legacyFile.toPath(), menuFile.toPath(), StandardCopyOption.REPLACE_EXISTING);
                getLogger().info("Moved " + fileName + " to the menus folder.");
            } catch (IOException exception) {
                getLogger().warning("Could not move " + fileName + " to the menus folder: " + exception.getMessage());
            }
        }

        if (!menuFile.exists()) {
            saveResource("menus/" + fileName, false);
        }
    }

    public void updateBundledConfigurationDefaults() {
        mergeResourceDefaults("config.yml");
        mergeResourceDefaults("message.yml");
    }

    private void mergeResourceDefaults(String resourcePath) {
        File targetFile = new File(getDataFolder(), resourcePath);
        if (!targetFile.exists()) {
            return;
        }

        try (InputStream resource = getResource(resourcePath)) {
            if (resource == null) {
                return;
            }

            YamlConfiguration defaults = YamlConfiguration.loadConfiguration(
                    new InputStreamReader(resource, StandardCharsets.UTF_8));
            YamlConfiguration current = YamlConfiguration.loadConfiguration(targetFile);
            if (mergeMissingKeys(defaults, current)) {

                copyUserValues(current, defaults);
                defaults.save(targetFile);
                getLogger().info("Updated new settings in " + resourcePath + ".");
            }
        } catch (IOException exception) {
            getLogger().warning("Could not update " + resourcePath + ": " + exception.getMessage());
        }
    }

    private boolean mergeMissingKeys(ConfigurationSection defaults, ConfigurationSection current) {
        boolean changed = false;
        for (String key : defaults.getKeys(false)) {
            if (!current.contains(key)) {
                current.set(key, defaults.get(key));
                changed = true;
            } else if (defaults.isConfigurationSection(key) && current.isConfigurationSection(key)) {
                changed |= mergeMissingKeys(defaults.getConfigurationSection(key), current.getConfigurationSection(key));
            }
        }
        return changed;
    }

    private void copyUserValues(ConfigurationSection source, ConfigurationSection destination) {
        for (String key : source.getKeys(false)) {
            if (source.isConfigurationSection(key) && destination.isConfigurationSection(key)) {
                copyUserValues(source.getConfigurationSection(key), destination.getConfigurationSection(key));
            } else {
                destination.set(key, source.get(key));
            }
        }
    }

    public static MimiAFK getInstance() {
        return instance;
    }

    public DatabaseManager getDatabaseManager() {
        return databaseManager;
    }

    public ZoneManager getZoneManager() {
        return zoneManager;
    }

    public RewardManager getRewardManager() {
        return rewardManager;
    }

    public ShopManager getShopManager() {
        return shopManager;
    }

    public MultiplierManager getMultiplierManager() {
        return multiplierManager;
    }

    public MessageManager getMessageManager() {
        return messageManager;
    }

    public NamespacedKey getNamespaceKey() {
        return namespaceKey;
    }

    public TopsMenuManager getTopsMenuManager() {
        return topsMenuManager;
    }

    public SelectionManager getSelectionManager() {
        return selectionManager;
    }

    public String getLatestVersion() {
        return latestVersion;
    }
}
