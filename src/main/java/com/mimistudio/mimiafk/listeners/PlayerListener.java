package com.mimistudio.mimiafk.listeners;

import com.mimistudio.mimiafk.MimiAFK;
import com.mimistudio.mimiafk.data.ShopItem;
import com.mimistudio.mimiafk.managers.TopsMenuManager;
import com.mimistudio.mimiafk.utils.CommandPlaceholderUtils;
import com.mimistudio.mimiafk.utils.ColorUtils;
import com.mimistudio.mimiafk.data.Zone;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;

public class PlayerListener implements Listener {

    private final MimiAFK plugin;

    public PlayerListener(MimiAFK plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        plugin.getRewardManager().unloadPlayer(event.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        plugin.getDatabaseManager().updateUsername(player.getUniqueId(), player.getName());

        if (player.hasPermission("mimiafk.admin") || player.isOp()) {
            String latest = plugin.getLatestVersion();
            if (latest != null) {
                player.sendMessage(ColorUtils.color("&6&lMimiAFK &8&l» &eA new update is available: &cv" + latest + "&e! (Current: &7v" + plugin.getDescription().getVersion() + "&e)"));
                player.sendMessage(ColorUtils.color("&6&lMimiAFK &8&l» &eDownload here: &bhttps://www.spigotmc.org/resources/mimiafk.137250/"));
            }
        }
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        Player player = event.getPlayer();
        ItemStack item = event.getItem();
        if (item == null || !item.hasItemMeta()) {
            return;
        }
        if (item.getItemMeta().getPersistentDataContainer().has(plugin.getNamespaceKey(), PersistentDataType.STRING)) {
            event.setCancelled(true);
            com.mimistudio.mimiafk.managers.SelectionManager selMgr = plugin.getSelectionManager();

            if (event.getAction() == Action.LEFT_CLICK_BLOCK) {
                selMgr.setPos1(player.getUniqueId(), event.getClickedBlock().getLocation());
                player.sendMessage(plugin.getMessageManager().getMessage("wand-first-pos"));
            } else if (event.getAction() == Action.RIGHT_CLICK_BLOCK) {
                selMgr.setPos2(player.getUniqueId(), event.getClickedBlock().getLocation());
                player.sendMessage(plugin.getMessageManager().getMessage("wand-second-pos"));
            }
        }
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        String title = event.getView().getTitle();
        boolean isShop = title.equals(plugin.getShopManager().getInventoryTitle());
        boolean isTops = plugin.getTopsMenuManager().isTopsInventory(title);

        if (!isShop && !isTops) {
            return;
        }

        event.setCancelled(true);
        event.setResult(org.bukkit.event.Event.Result.DENY);

        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }

        if (event.getClickedInventory() != null && event.getClickedInventory().equals(event.getView().getTopInventory())) {
            if (isShop) {
                ShopItem shopItem = plugin.getShopManager().getItemBySlot(event.getRawSlot());
                if (shopItem == null) return;

                if (shopItem.isSinglePurchase() && plugin.getDatabaseManager().getPurchasedUpgrades(player.getUniqueId()).contains(shopItem.getId())) {
                    player.sendMessage(plugin.getMessageManager().getMessage("shop-already-purchased", "&cYou already purchased this!"));
                    return;
                }

                double voids = plugin.getDatabaseManager().getVoids(player.getUniqueId());
                if (voids < shopItem.getPrice()) {
                    player.sendMessage(plugin.getMessageManager().getMessage("shop-not-enough"));
                    return;
                }

                plugin.getDatabaseManager().removeVoids(player.getUniqueId(), shopItem.getPrice());
                if (shopItem.isSinglePurchase()) {
                    plugin.getDatabaseManager().addPurchasedUpgrade(player.getUniqueId(), shopItem.getId());
                }
                for (String cmd : shopItem.getCommands()) {
                    Bukkit.dispatchCommand(Bukkit.getConsoleSender(), CommandPlaceholderUtils.replacePlayerPlaceholders(cmd, player));
                }
                player.sendMessage(plugin.getMessageManager().getMessage("shop-purchase-success"));
            } else if (isTops) {
                TopsMenuManager.Category currentCategory = plugin.getTopsMenuManager().getCategoryFromTitle(title);
                TopsMenuManager.Category targetCategory = plugin.getTopsMenuManager().getCategoryForSlot(event.getRawSlot());
                if (targetCategory != null && targetCategory != currentCategory) {
                    player.openInventory(plugin.getTopsMenuManager().createInventory(targetCategory, player));
                }
            }
        }
    }

    @EventHandler
    public void onInventoryClose(InventoryCloseEvent event) {
        String title = event.getView().getTitle();
        if (title.equals(plugin.getShopManager().getInventoryTitle()) || plugin.getTopsMenuManager().isTopsInventory(title)) {
            if (event.getPlayer() instanceof Player player) {
                com.mimistudio.mimiafk.utils.SchedulerUtils.runOnPlayerRegion(plugin, player, player::updateInventory);
            }
        }
    }

    @EventHandler
    public void onMove(PlayerMoveEvent event) {
        Location to = event.getTo();
        if (to == null) return;

        Location from = event.getFrom();
        if (from.getBlockX() == to.getBlockX() && from.getBlockY() == to.getBlockY() && from.getBlockZ() == to.getBlockZ()) {
            return;
        }

        Player player = event.getPlayer();
        Zone zone = plugin.getZoneManager().getZoneAt(to);
        if (zone != null && !plugin.getRewardManager().hasZonePermission(player, zone)) {
            plugin.getRewardManager().repelPlayerFromZone(player, zone, from, to);
        }
    }

    @EventHandler
    public void onTeleport(PlayerTeleportEvent event) {
        Location to = event.getTo();
        if (to == null) return;

        Player player = event.getPlayer();
        Zone zone = plugin.getZoneManager().getZoneAt(to);
        if (zone != null && !plugin.getRewardManager().hasZonePermission(player, zone)) {
            event.setCancelled(true);
            plugin.getRewardManager().repelPlayerFromZone(player, zone, event.getFrom(), to);
        }
    }

    @EventHandler
    public void onInventoryDrag(InventoryDragEvent event) {
        String title = event.getView().getTitle();
        if (title.equals(plugin.getShopManager().getInventoryTitle()) || plugin.getTopsMenuManager().isTopsInventory(title)) {
            event.setCancelled(true);
            event.setResult(org.bukkit.event.Event.Result.DENY);
        }
    }
}
