package com.mimistudio.mimiafk.managers;

import com.mimistudio.mimiafk.MimiAFK;
import com.mimistudio.mimiafk.data.LeaderboardEntry;
import com.mimistudio.mimiafk.utils.ColorUtils;
import com.mimistudio.mimiafk.utils.FormatUtils;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.entity.Player;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

public class TopsMenuManager {

    public enum Category {
        VOIDS,
        TIME
    }

    private final MimiAFK plugin;
    private FileConfiguration config;
    private String inventoryTitle;
    private int inventorySize;
    private ItemStack backgroundItem;
    private List<Integer> backgroundSlots = new ArrayList<>();
    private int voidsCategorySlot;
    private int timeCategorySlot;
    private List<Integer> entrySlots = new ArrayList<>();

    public TopsMenuManager(MimiAFK plugin) {
        this.plugin = plugin;
        load();
    }

    public void load() {
        File file = new File(new File(plugin.getDataFolder(), "menus"), "tops.yml");
        if (!file.exists()) {
            plugin.saveResource("menus/tops.yml", false);
        }

        this.config = YamlConfiguration.loadConfiguration(file);
        this.inventoryTitle = ColorUtils.color(config.getString("title", "&5&lTops &8| &f<category>"));
        this.inventorySize = config.getInt("size", 45);
        this.backgroundSlots = config.getIntegerList("background.slots");
        this.voidsCategorySlot = config.getInt("categories.voids.slot", 11);
        this.timeCategorySlot = config.getInt("categories.time.slot", 15);
        this.entrySlots = config.getIntegerList("entries.slots");
        this.backgroundItem = createSimpleItem(
                config.getString("background.material", "BLACK_STAINED_GLASS_PANE"),
                config.getString("background.name", "&0"),
                config.getStringList("background.lore")
        );
    }

    public Inventory createInventory(Category category, Player viewer) {
        Inventory inventory = Bukkit.createInventory(null, inventorySize, getInventoryTitle(category));

        if (backgroundItem != null) {
            for (int slot : backgroundSlots) {
                if (slot >= 0 && slot < inventorySize) {
                    inventory.setItem(slot, backgroundItem);
                }
            }
        }

        inventory.setItem(voidsCategorySlot, createCategoryItem(Category.VOIDS, category == Category.VOIDS));
        inventory.setItem(timeCategorySlot, createCategoryItem(Category.TIME, category == Category.TIME));
        addPlayerStatsItem(inventory, viewer);

        List<LeaderboardEntry> entries = category == Category.VOIDS
                ? plugin.getDatabaseManager().getTopVoids(entrySlots.size())
                : plugin.getDatabaseManager().getTopAfkTime(entrySlots.size());

        for (int i = 0; i < entrySlots.size(); i++) {
            int slot = entrySlots.get(i);
            if (slot < 0 || slot >= inventorySize) {
                continue;
            }

            if (i < entries.size()) {
                inventory.setItem(slot, createEntryItem(category, i + 1, entries.get(i)));
            } else {
                inventory.setItem(slot, createEmptyEntryItem(i + 1));
            }
        }

        return inventory;
    }

    public Inventory createInventory(Category category) {
        return createInventory(category, null);
    }

    public boolean isTopsInventory(String title) {
        return title != null && (title.equals(getInventoryTitle(Category.VOIDS)) || title.equals(getInventoryTitle(Category.TIME)));
    }

    public Category getCategoryFromTitle(String title) {
        if (title != null && title.equals(getInventoryTitle(Category.TIME))) {
            return Category.TIME;
        }
        return Category.VOIDS;
    }

    public Category getCategoryForSlot(int rawSlot) {
        if (rawSlot == voidsCategorySlot) {
            return Category.VOIDS;
        }
        if (rawSlot == timeCategorySlot) {
            return Category.TIME;
        }
        return null;
    }

    public String getInventoryTitle(Category category) {
        String categoryName = category == Category.VOIDS
                ? config.getString("categories.voids.label", "Voids")
                : config.getString("categories.time.label", "AFK Time");
        return ColorUtils.color(inventoryTitle.replace("<category>", categoryName));
    }

    private ItemStack createCategoryItem(Category category, boolean active) {
        String path = category == Category.VOIDS ? "categories.voids." : "categories.time.";
        String suffix = active ? "active" : "inactive";
        ItemStack item = createSimpleItem(
                config.getString(path + "material", "PAPER"),
                config.getString(path + "name-" + suffix, "&fCategory"),
                config.getStringList(path + "lore-" + suffix)
        );
        String texture = config.getString(path + "texture");
        if (texture != null && item.getType() == Material.PLAYER_HEAD) {
            ItemMeta meta = item.getItemMeta();
            if (meta instanceof SkullMeta skullMeta) {
                com.mimistudio.mimiafk.utils.ItemUtils.applyHeadTexture(plugin.getLogger(), skullMeta, texture);
                item.setItemMeta(skullMeta);
            }
        }
        return item;
    }

    private ItemStack createEntryItem(Category category, int position, LeaderboardEntry entry) {
        ItemStack item = new ItemStack(Material.PLAYER_HEAD);
        ItemMeta rawMeta = item.getItemMeta();
        if (!(rawMeta instanceof SkullMeta meta)) {
            return item;
        }

        String playerName = entry.username();
        if (playerName == null || playerName.isBlank()) {
            playerName = "Unknown";
        }

        Player onlinePlayer = Bukkit.getPlayer(entry.uuid());
        if (onlinePlayer != null) {

            meta.setOwnerProfile(onlinePlayer.getPlayerProfile());
        } else {

            if (!playerName.equals("Unknown")) {
                meta.setOwner(playerName);
            }
        }

        String value = category == Category.VOIDS
                ? FormatUtils.formatAmount(entry.voids())
                : FormatUtils.formatDurationSeconds(entry.afkTimeSeconds());

        String name = config.getString("entries.name", "&#c084fc#<position> &#ffffff<player>");
        meta.setDisplayName(ColorUtils.color(applyEntryPlaceholders(name, position, playerName, value, entry)));

        List<String> lore = new ArrayList<>();
        for (String line : config.getStringList("entries.lore")) {
            lore.add(ColorUtils.color(applyEntryPlaceholders(line, position, playerName, value, entry)));
        }
        meta.setLore(lore);
        item.setItemMeta(meta);
        return item;
    }

    private ItemStack createEmptyEntryItem(int position) {
        return createSimpleItem(
                config.getString("empty-entry.material", "GRAY_STAINED_GLASS_PANE"),
                replacePosition(config.getString("empty-entry.name", "&7#<position> &fUnknown"), position),
                replacePosition(config.getStringList("empty-entry.lore"), position)
        );
    }

    private void addPlayerStatsItem(Inventory inventory, Player player) {
        if (player == null) {
            return;
        }

        int slot = config.getInt("your-stats.slot", 13);
        if (slot < 0 || slot >= inventorySize) {
            return;
        }

        Material material = Material.matchMaterial(config.getString("your-stats.material", "PLAYER_HEAD"));
        if (material == null) {
            material = Material.PLAYER_HEAD;
        }

        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return;
        }

        if (meta instanceof SkullMeta skullMeta) {

            skullMeta.setOwnerProfile(player.getPlayerProfile());
        }

        double voids = plugin.getDatabaseManager().getVoids(player.getUniqueId());
        long afkTime = plugin.getDatabaseManager().getAfkTimeSeconds(player.getUniqueId());
        String name = config.getString("your-stats.name", "&dYour Stats");
        meta.setDisplayName(ColorUtils.color(applyPlayerPlaceholders(name, player, voids, afkTime)));

        List<String> lore = new ArrayList<>();
        List<String> configuredLore = config.getStringList("your-stats.lore");
        if (configuredLore.isEmpty()) {
            configuredLore = List.of(
                    "&7Voids: &f<voids>",
                    "&7AFK Time: &f<time>",
                    "&7Void Position: &f<voids_position>",
                    "&7AFK Time Position: &f<time_position>"
            );
        }
        for (String line : configuredLore) {
            lore.add(ColorUtils.color(applyPlayerPlaceholders(line, player, voids, afkTime)));
        }
        meta.setLore(lore);
        item.setItemMeta(meta);
        inventory.setItem(slot, item);
    }

    private ItemStack createSimpleItem(String materialName, String displayName, List<String> loreLines) {
        Material material = Material.matchMaterial(materialName);
        if (material == null) {
            material = Material.STONE;
        }

        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return item;
        }

        meta.setDisplayName(ColorUtils.color(displayName));
        List<String> lore = new ArrayList<>();
        for (String line : loreLines) {
            lore.add(ColorUtils.color(line));
        }
        meta.setLore(lore);
        item.setItemMeta(meta);
        return item;
    }

    private List<String> replacePosition(List<String> lines, int position) {
        List<String> replaced = new ArrayList<>();
        for (String line : lines) {
            replaced.add(line.replace("<position>", String.valueOf(position)));
        }
        return replaced;
    }

    private String replacePosition(String text, int position) {
        return text == null ? "" : text.replace("<position>", String.valueOf(position));
    }

    private String applyEntryPlaceholders(String text, int position, String playerName, String value, LeaderboardEntry entry) {
        return text
                .replace("<position>", String.valueOf(position))
                .replace("<player>", playerName)
                .replace("<value>", value)
                .replace("<uuid>", entry.uuid().toString())
                .replace("<voids>", FormatUtils.formatAmount(entry.voids()))
                .replace("<time>", FormatUtils.formatDurationSeconds(entry.afkTimeSeconds()));
    }

    private String applyPlayerPlaceholders(String text, Player player, double voids, long afkTime) {
        return text
                .replace("<player>", player.getName())
                .replace("<voids>", FormatUtils.formatAmount(voids))
                .replace("<time>", FormatUtils.formatDurationSeconds(afkTime))
                .replace("<voids_position>", formatPosition(plugin.getDatabaseManager().getVoidsPosition(player.getUniqueId())))
                .replace("<time_position>", formatPosition(plugin.getDatabaseManager().getAfkTimePosition(player.getUniqueId())));
    }

    private String formatPosition(int position) {
        return position > 0 ? "#" + position : "Unranked";
    }
}
