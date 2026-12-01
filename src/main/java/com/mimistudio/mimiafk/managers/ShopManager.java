package com.mimistudio.mimiafk.managers;

import com.mimistudio.mimiafk.MimiAFK;
import com.mimistudio.mimiafk.data.ShopItem;
import com.mimistudio.mimiafk.utils.ColorUtils;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;
import org.bukkit.profile.PlayerTextures;

import java.io.BufferedReader;
import java.io.File;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class ShopManager {

    private static final Pattern TEXTURE_URL_PATTERN = Pattern.compile("\"url\"\\s*:\\s*\"(https?://textures\\.minecraft\\.net/texture/[A-Za-z0-9]+)\"");
    private static final Pattern BASE64_VALUE_PATTERN = Pattern.compile("value\\s*[:=]\\s*\"([A-Za-z0-9+/=]+)\"");

    private final MimiAFK plugin;
    private final Map<String, ShopItem> items = new HashMap<>();
    private String inventoryTitle;
    private int inventorySize;
    private ItemStack backgroundItem;
    private List<Integer> backgroundSlots = new ArrayList<>();

    public ShopManager(MimiAFK plugin) {
        this.plugin = plugin;
        loadShop();
    }

    public void loadShop() {
        items.clear();
        backgroundSlots.clear();
        File file = new File(new File(plugin.getDataFolder(), "menus"), "shop.yml");
        if (!file.exists()) {
            plugin.saveResource("menus/shop.yml", false);
        }
        FileConfiguration config = YamlConfiguration.loadConfiguration(file);

        this.inventoryTitle = ColorUtils.color(config.getString("title", "&d&lAFK Shop"));
        this.inventorySize = config.getInt("size", 54);

        ConfigurationSection backgroundSection = config.getConfigurationSection("background");
        if (backgroundSection != null) {
            String bgMaterialStr = backgroundSection.getString("material", "BLACK_STAINED_GLASS_PANE");
            String bgName = backgroundSection.getString("name", " ");
            List<String> bgLore = backgroundSection.getStringList("lore");
            Material bgMaterial = Material.matchMaterial(bgMaterialStr);
            if (bgMaterial == null) bgMaterial = Material.BLACK_STAINED_GLASS_PANE;
            backgroundItem = new ItemStack(bgMaterial);
            ItemMeta bgMeta = backgroundItem.getItemMeta();
            if (bgMeta != null) {
                bgMeta.setDisplayName(ColorUtils.color(bgName));
                List<String> coloredBgLore = new ArrayList<>();
                for (String line : bgLore) {
                    coloredBgLore.add(ColorUtils.color(line));
                }
                bgMeta.setLore(coloredBgLore);
                backgroundItem.setItemMeta(bgMeta);
            }
            backgroundSlots = backgroundSection.getIntegerList("slots");
        }

        ConfigurationSection itemsSection = config.getConfigurationSection("items");
        if (itemsSection != null) {
            for (String key : itemsSection.getKeys(false)) {
                ConfigurationSection itemSection = itemsSection.getConfigurationSection(key);
                int slot = itemSection.getInt("slot");
                String material = itemSection.getString("material", "STONE");
                String displayName = itemSection.getString("name", "Item");
                List<String> lore = itemSection.getStringList("lore");
                double price = itemSection.getDouble("price", 0);
                List<String> commands = itemSection.getStringList("commands");
                int customModelData = itemSection.getInt("custom-model-data", 0);
                String texture = itemSection.getString("texture", null);

                boolean singlePurchase = itemSection.contains("single-purchase")
                        ? itemSection.getBoolean("single-purchase")
                        : false;
                items.put(key, new ShopItem(key, slot, material, displayName, lore, price, commands, customModelData, texture, singlePurchase));
            }
        }
    }

    public Inventory createShopInventory() {
        Inventory inv = Bukkit.createInventory(null, inventorySize, inventoryTitle);

        if (backgroundItem != null && !backgroundSlots.isEmpty()) {
            for (int slot : backgroundSlots) {
                if (slot >= 0 && slot < inventorySize) {
                    inv.setItem(slot, backgroundItem);
                }
            }
        }

        for (ShopItem item : items.values()) {
            ItemStack is = createItem(item);
            if (item.getSlot() >= 0 && item.getSlot() < inventorySize) {
                inv.setItem(item.getSlot(), is);
            }
        }

        return inv;
    }

    private ItemStack createItem(ShopItem item) {
        Material mat = Material.matchMaterial(item.getMaterial());
        if (mat == null) mat = Material.STONE;
        ItemStack is = new ItemStack(mat);
        ItemMeta meta = is.getItemMeta();

        if (meta != null) {
            meta.setDisplayName(ColorUtils.color(item.getDisplayName()));
            List<String> coloredLore = new ArrayList<>();
            for (String line : item.getLore()) {
                coloredLore.add(ColorUtils.color(line));
            }
            meta.setLore(coloredLore);
            if (item.getCustomModelData() > 0) {
                meta.setCustomModelData(item.getCustomModelData());
            }

            if (mat == Material.PLAYER_HEAD && item.getTexture() != null && !item.getTexture().isEmpty()) {
                com.mimistudio.mimiafk.utils.ItemUtils.applyHeadTexture(plugin.getLogger(), (SkullMeta) meta, item.getTexture());
            }

            is.setItemMeta(meta);
        }
        return is;
    }

    public ShopItem getItemBySlot(int slot) {
        for (ShopItem item : items.values()) {
            if (item.getSlot() == slot && item.getPrice() > 0) {
                return item;
            }
        }
        return null;
    }

    public java.util.Map<String, ShopItem> getItems() {
        return items;
    }

    public String getInventoryTitle() {
        return inventoryTitle;
    }
}
