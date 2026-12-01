package com.mimistudio.mimiafk.data;

import java.util.List;

public class ShopItem {
    private final String id;
    private final int slot;
    private final String material;
    private final String displayName;
    private final List<String> lore;
    private final double price;
    private final List<String> commands;
    private final int customModelData;
    private final String texture;
    private final boolean singlePurchase;

    public ShopItem(String id, int slot, String material, String displayName, List<String> lore,
                    double price, List<String> commands, int customModelData, String texture, boolean singlePurchase) {
        this.id = id;
        this.slot = slot;
        this.material = material;
        this.displayName = displayName;
        this.lore = lore;
        this.price = price;
        this.commands = commands;
        this.customModelData = customModelData;
        this.texture = texture;
        this.singlePurchase = singlePurchase;
    }

    public String getId() { return id; }
    public int getSlot() { return slot; }
    public String getMaterial() { return material; }
    public String getDisplayName() { return displayName; }
    public List<String> getLore() { return lore; }
    public double getPrice() { return price; }
    public List<String> getCommands() { return commands; }
    public int getCustomModelData() { return customModelData; }
    public String getTexture() { return texture; }
    public boolean isSinglePurchase() { return singlePurchase; }
}
