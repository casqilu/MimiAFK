package com.mimistudio.mimiafk.commands;

import com.mimistudio.mimiafk.MimiAFK;
import com.mimistudio.mimiafk.data.Zone;
import com.mimistudio.mimiafk.managers.SelectionManager;
import com.mimistudio.mimiafk.managers.TopsMenuManager;
import com.mimistudio.mimiafk.shapes.CuboidShape;
import com.mimistudio.mimiafk.shapes.CylinderShape;
import com.mimistudio.mimiafk.shapes.ShapeType;
import com.mimistudio.mimiafk.shapes.ZoneShape;
import com.mimistudio.mimiafk.utils.ColorUtils;
import com.mimistudio.mimiafk.utils.FormatUtils;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class MainCommand implements CommandExecutor, TabCompleter {

    private final MimiAFK plugin;

    public MainCommand(MimiAFK plugin) {
        this.plugin = plugin;
        plugin.getCommand("mimiafk").setExecutor(this);
        plugin.getCommand("mimiafk").setTabCompleter(this);
    }

    @Deprecated
    public java.util.Map<UUID, Location[]> getWandSelections() {

        return new java.util.HashMap<>();
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, @NotNull String[] args) {
        if (args.length == 0) {
            sendHelp(sender);
            return true;
        }

        switch (args[0].toLowerCase()) {
            case "wand"     -> handleWand(sender);
            case "shape"    -> handleShape(sender, args);
            case "create"   -> handleCreate(sender, args);
            case "redefine" -> handleRedefine(sender, args);
            case "delete"   -> handleDelete(sender, args);
            case "reload"   -> handleReload(sender);
            case "voids"    -> handleVoids(sender, args);
            case "shop"     -> handleShop(sender);
            case "tops"     -> handleTops(sender, args);
            default         -> sendHelp(sender);
        }
        return true;
    }

    @Override
    public @Nullable List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String alias, @NotNull String[] args) {
        List<String> completions = new ArrayList<>();
        if (args.length == 1) {
            if (sender.hasPermission("mimiafk.admin")) {
                completions.add("wand");
                completions.add("shape");
                completions.add("create");
                completions.add("redefine");
                completions.add("delete");
                completions.add("reload");
            }
            completions.add("voids");
            completions.add("shop");
            completions.add("tops");
        } else if (args.length == 2) {
            if (args[0].equalsIgnoreCase("shape") && sender.hasPermission("mimiafk.admin")) {
                completions.add("cuboid");
                completions.add("cylinder");
            } else if (args[0].equalsIgnoreCase("tops")) {
                completions.add("voids");
                completions.add("time");
            } else if (args[0].equalsIgnoreCase("voids")) {
                completions.add("pay");
                if (sender.hasPermission("mimiafk.admin")) {
                    completions.add("see");
                    completions.add("give");
                    completions.add("remove");
                    completions.add("set");
                }
            } else if (args[0].equalsIgnoreCase("delete") && sender.hasPermission("mimiafk.admin")) {
                completions.addAll(plugin.getZoneManager().getZones().keySet());
            } else if (args[0].equalsIgnoreCase("redefine") && sender.hasPermission("mimiafk.admin")) {
                completions.addAll(plugin.getZoneManager().getZones().keySet());
            }
        } else if (args.length == 3) {
            if (args[0].equalsIgnoreCase("voids") &&
                    (args[1].equalsIgnoreCase("see") || args[1].equalsIgnoreCase("give") ||
                     args[1].equalsIgnoreCase("remove") || args[1].equalsIgnoreCase("set") ||
                     args[1].equalsIgnoreCase("pay"))) {
                for (Player p : Bukkit.getOnlinePlayers()) {
                    completions.add(p.getName());
                }
            }
        }
        return completions;
    }

    private void sendHelp(CommandSender sender) {
        sender.sendMessage(ColorUtils.color(plugin.getMessageManager().getNoPrefixMessage("help-header")));
        if (sender.hasPermission("mimiafk.admin")) {
            sender.sendMessage(ColorUtils.color(plugin.getMessageManager().getNoPrefixMessage("help-admin-wand")));
            sender.sendMessage(ColorUtils.color(plugin.getMessageManager().getNoPrefixMessage("help-admin-shape")));
            sender.sendMessage(ColorUtils.color(plugin.getMessageManager().getNoPrefixMessage("help-admin-create")));
            sender.sendMessage(ColorUtils.color(plugin.getMessageManager().getNoPrefixMessage("help-admin-redefine")));
            sender.sendMessage(ColorUtils.color(plugin.getMessageManager().getNoPrefixMessage("help-admin-delete")));
            sender.sendMessage(ColorUtils.color(plugin.getMessageManager().getNoPrefixMessage("help-admin-reload")));
            sender.sendMessage(ColorUtils.color(plugin.getMessageManager().getNoPrefixMessage("help-admin-voids-see")));
            sender.sendMessage(ColorUtils.color(plugin.getMessageManager().getNoPrefixMessage("help-admin-voids-give")));
            sender.sendMessage(ColorUtils.color(plugin.getMessageManager().getNoPrefixMessage("help-admin-voids-remove")));
            sender.sendMessage(ColorUtils.color(plugin.getMessageManager().getNoPrefixMessage("help-admin-voids-set")));
        }
        sender.sendMessage(ColorUtils.color(plugin.getMessageManager().getNoPrefixMessage("help-voids")));
        sender.sendMessage(ColorUtils.color(plugin.getMessageManager().getNoPrefixMessage("help-voids-pay")));
        sender.sendMessage(ColorUtils.color(plugin.getMessageManager().getNoPrefixMessage("help-shop")));
        sender.sendMessage(ColorUtils.color(plugin.getMessageManager().getNoPrefixMessage("help-tops")));
    }

    private void handleWand(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(ColorUtils.color(plugin.getMessageManager().getMessage("only-players")));
            return;
        }
        if (!player.hasPermission("mimiafk.admin")) {
            sender.sendMessage(ColorUtils.color(plugin.getMessageManager().getMessage("no-permission")));
            return;
        }

        Material material = Material.matchMaterial(plugin.getConfig().getString("wand.material", "GOLDEN_AXE"));
        if (material == null) material = Material.GOLDEN_AXE;
        ItemStack wand = new ItemStack(material);
        ItemMeta meta = wand.getItemMeta();
        if (meta != null) {
            meta.setDisplayName(ColorUtils.color(plugin.getConfig().getString("wand.name", "&6&lAFK Zone Wand")));
            List<String> lore = new ArrayList<>();
            for (String line : plugin.getConfig().getStringList("wand.lore")) {
                lore.add(ColorUtils.color(line));
            }
            meta.setLore(lore);
            int cmdData = plugin.getConfig().getInt("wand.custom-model-data", 0);
            if (cmdData > 0) {
                meta.setCustomModelData(cmdData);
            }
            meta.getPersistentDataContainer().set(plugin.getNamespaceKey(), PersistentDataType.STRING, "mimiafk_wand");
            wand.setItemMeta(meta);
        }
        player.getInventory().addItem(wand);
        player.sendMessage(ColorUtils.color(plugin.getMessageManager().getMessage("wand-received")));
    }

    private void handleShape(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(ColorUtils.color(plugin.getMessageManager().getMessage("only-players")));
            return;
        }
        if (!player.hasPermission("mimiafk.admin")) {
            sender.sendMessage(ColorUtils.color(plugin.getMessageManager().getMessage("no-permission")));
            return;
        }
        if (args.length < 2) {
            sendHelp(sender);
            return;
        }
        ShapeType shape;
        try {
            shape = ShapeType.valueOf(args[1].toUpperCase());
        } catch (IllegalArgumentException e) {
            String msg = plugin.getMessageManager().getMessage("shape-invalid")
                    .replace("{shape}", args[1]);
            player.sendMessage(ColorUtils.color(msg));
            return;
        }

        plugin.getSelectionManager().setShape(player.getUniqueId(), shape);
        String msg = plugin.getMessageManager().getMessage("shape-selected")
                .replace("{shape}", shape.name());
        player.sendMessage(ColorUtils.color(msg));
    }

    private void handleCreate(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(ColorUtils.color(plugin.getMessageManager().getMessage("only-players")));
            return;
        }
        if (!player.hasPermission("mimiafk.admin")) {
            sender.sendMessage(ColorUtils.color(plugin.getMessageManager().getMessage("no-permission")));
            return;
        }
        if (args.length < 2) {
            sendHelp(sender);
            return;
        }
        String name = args[1];
        SelectionManager selMgr = plugin.getSelectionManager();
        UUID uuid = player.getUniqueId();

        if (!selMgr.hasSelection(uuid)) {
            sender.sendMessage(ColorUtils.color(plugin.getMessageManager().getMessage("select-pos-first")));
            return;
        }

        Location[] locs = selMgr.getSelections(uuid);
        ShapeType shapeType = selMgr.getShape(uuid);
        ZoneShape shape = buildShape(shapeType, locs[0], locs[1]);

        Zone zone = new Zone(name, "default", shape, 600, 60, "1", new ArrayList<>());
        plugin.getZoneManager().saveZone(zone);
        selMgr.clearSelection(uuid);

        String msg = plugin.getMessageManager().getMessage("zone-created").replace("{name}", name);
        sender.sendMessage(ColorUtils.color(msg));
    }

    private void handleRedefine(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(ColorUtils.color(plugin.getMessageManager().getMessage("only-players")));
            return;
        }
        if (!player.hasPermission("mimiafk.admin")) {
            sender.sendMessage(ColorUtils.color(plugin.getMessageManager().getMessage("no-permission")));
            return;
        }
        if (args.length < 2) {
            sendHelp(sender);
            return;
        }
        String name = args[1];
        Zone zone = plugin.getZoneManager().getZone(name);
        if (zone == null) {
            sender.sendMessage(ColorUtils.color(plugin.getMessageManager().getMessage("zone-not-found")));
            return;
        }

        SelectionManager selMgr = plugin.getSelectionManager();
        UUID uuid = player.getUniqueId();

        if (!selMgr.hasSelection(uuid)) {
            sender.sendMessage(ColorUtils.color(plugin.getMessageManager().getMessage("select-pos-first")));
            return;
        }

        Location[] locs = selMgr.getSelections(uuid);
        ShapeType shapeType = selMgr.getShape(uuid);
        ZoneShape newShape = buildShape(shapeType, locs[0], locs[1]);
        zone.setShape(newShape);
        plugin.getZoneManager().saveZone(zone);
        selMgr.clearSelection(uuid);

        String msg = plugin.getMessageManager().getMessage("zone-redefined").replace("{name}", name);
        sender.sendMessage(ColorUtils.color(msg));
    }

    private void handleDelete(CommandSender sender, String[] args) {
        if (!sender.hasPermission("mimiafk.admin")) {
            sender.sendMessage(ColorUtils.color(plugin.getMessageManager().getMessage("no-permission")));
            return;
        }
        if (args.length < 2) {
            sendHelp(sender);
            return;
        }
        String name = args[1];
        if (plugin.getZoneManager().getZone(name) == null) {
            sender.sendMessage(ColorUtils.color(plugin.getMessageManager().getMessage("zone-not-found")));
            return;
        }
        plugin.getZoneManager().deleteZone(name);
        sender.sendMessage(ColorUtils.color(plugin.getMessageManager().getMessage("zone-deleted")));
    }

    private void handleReload(CommandSender sender) {
        if (!sender.hasPermission("mimiafk.admin")) {
            sender.sendMessage(ColorUtils.color(plugin.getMessageManager().getMessage("no-permission")));
            return;
        }
        plugin.getRewardManager().cleanup();
        plugin.updateBundledConfigurationDefaults();
        plugin.reloadConfig();
        plugin.getZoneManager().loadZones();
        plugin.getShopManager().loadShop();
        plugin.getTopsMenuManager().load();
        plugin.getMultiplierManager().loadMultipliers();
        plugin.getMessageManager().loadMessages();
        sender.sendMessage(ColorUtils.color(plugin.getMessageManager().getMessage("plugin-reloaded")));
    }

    private void handleVoids(CommandSender sender, String[] args) {
        if (args.length == 1) {
            if (!(sender instanceof Player player)) {
                sender.sendMessage(ColorUtils.color(plugin.getMessageManager().getMessage("only-players")));
                return;
            }
            double voids = plugin.getDatabaseManager().getVoids(player.getUniqueId());
            String msg = plugin.getMessageManager().getMessage("voids-check")
                    .replace("{amount}", FormatUtils.formatAmount(voids))
                    .replace("{afk_time}", FormatUtils.formatDurationSeconds(plugin.getDatabaseManager().getAfkTimeSeconds(player.getUniqueId())));
            player.sendMessage(ColorUtils.color(msg));
        } else if (args.length >= 2) {
            switch (args[1].toLowerCase()) {
                case "pay"             -> handleVoidsPay(sender, args);
                case "see"             -> handleVoidsSee(sender, args);
                case "give", "remove", "set" -> handleVoidsAdmin(sender, args);
                default                -> sendHelp(sender);
            }
        }
    }

    private void handleVoidsSee(CommandSender sender, String[] args) {
        if (!sender.hasPermission("mimiafk.admin")) {
            sender.sendMessage(ColorUtils.color(plugin.getMessageManager().getMessage("no-permission")));
            return;
        }
        if (args.length < 3) { sendHelp(sender); return; }
        Player target = Bukkit.getPlayer(args[2]);
        if (target == null) {
            sender.sendMessage(ColorUtils.color(plugin.getMessageManager().getMessage("voids-player-not-found")));
            return;
        }
        double voids = plugin.getDatabaseManager().getVoids(target.getUniqueId());
        String msg = plugin.getMessageManager().getMessage("voids-see")
                .replace("{player}", target.getName())
                .replace("{amount}", String.valueOf(voids));
        sender.sendMessage(ColorUtils.color(msg));
    }

    private void handleVoidsAdmin(CommandSender sender, String[] args) {
        if (!sender.hasPermission("mimiafk.admin")) {
            sender.sendMessage(ColorUtils.color(plugin.getMessageManager().getMessage("no-permission")));
            return;
        }
        if (args.length < 4) { sendHelp(sender); return; }
        Player target = Bukkit.getPlayer(args[2]);
        if (target == null) {
            sender.sendMessage(ColorUtils.color(plugin.getMessageManager().getMessage("voids-player-not-found")));
            return;
        }
        double amount;
        try {
            amount = Double.parseDouble(args[3]);
        } catch (NumberFormatException e) {
            sender.sendMessage(ColorUtils.color(plugin.getMessageManager().getMessage("voids-invalid-amount")));
            return;
        }
        if (args[1].equalsIgnoreCase("give")) {
            plugin.getDatabaseManager().addVoids(target.getUniqueId(), amount);
            sender.sendMessage(ColorUtils.color(plugin.getMessageManager().getMessage("voids-given")
                    .replace("{amount}", FormatUtils.formatAmount(amount)).replace("{player}", target.getName())));
        } else if (args[1].equalsIgnoreCase("remove")) {
            plugin.getDatabaseManager().removeVoids(target.getUniqueId(), amount);
            sender.sendMessage(ColorUtils.color(plugin.getMessageManager().getMessage("voids-removed")
                    .replace("{amount}", FormatUtils.formatAmount(amount)).replace("{player}", target.getName())));
        } else if (args[1].equalsIgnoreCase("set")) {
            plugin.getDatabaseManager().setVoids(target.getUniqueId(), amount);
            sender.sendMessage(ColorUtils.color(plugin.getMessageManager().getMessage("voids-set")
                    .replace("{amount}", FormatUtils.formatAmount(amount)).replace("{player}", target.getName())));
        }
    }

    private void handleVoidsPay(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(ColorUtils.color(plugin.getMessageManager().getMessage("only-players")));
            return;
        }
        if (args.length < 4) { sendHelp(sender); return; }
        Player target = Bukkit.getPlayer(args[2]);
        if (target == null) {
            player.sendMessage(ColorUtils.color(plugin.getMessageManager().getMessage("voids-player-not-found")));
            return;
        }
        if (target == player) {
            player.sendMessage(ColorUtils.color(plugin.getMessageManager().getMessage("voids-invalid-amount")));
            return;
        }
        double amount;
        try {
            amount = Double.parseDouble(args[3]);
        } catch (NumberFormatException e) {
            player.sendMessage(ColorUtils.color(plugin.getMessageManager().getMessage("voids-invalid-amount")));
            return;
        }
        if (amount <= 0) {
            player.sendMessage(ColorUtils.color(plugin.getMessageManager().getMessage("voids-invalid-amount")));
            return;
        }
        double playerVoids = plugin.getDatabaseManager().getVoids(player.getUniqueId());
        if (playerVoids < amount) {
            player.sendMessage(ColorUtils.color(plugin.getMessageManager().getMessage("voids-not-enough")));
            return;
        }
        plugin.getDatabaseManager().removeVoids(player.getUniqueId(), amount);
        plugin.getDatabaseManager().addVoids(target.getUniqueId(), amount);
        player.sendMessage(ColorUtils.color(plugin.getMessageManager().getMessage("voids-pay-success")
                .replace("{amount}", FormatUtils.formatAmount(amount)).replace("{player}", target.getName())));
        target.sendMessage(ColorUtils.color(plugin.getMessageManager().getMessage("voids-pay-received")
                .replace("{amount}", FormatUtils.formatAmount(amount)).replace("{player}", player.getName())));
    }

    private void handleShop(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(ColorUtils.color(plugin.getMessageManager().getMessage("only-players")));
            return;
        }
        player.openInventory(plugin.getShopManager().createShopInventory());
    }

    private void handleTops(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage(ColorUtils.color(plugin.getMessageManager().getMessage("only-players")));
            return;
        }
        TopsMenuManager.Category category = TopsMenuManager.Category.VOIDS;
        if (args.length >= 2 && args[1].equalsIgnoreCase("time")) {
            category = TopsMenuManager.Category.TIME;
        }
        player.openInventory(plugin.getTopsMenuManager().createInventory(category, player));
    }

    private ZoneShape buildShape(ShapeType type, Location pos1, Location pos2) {
        if (pos1 == null || pos2 == null || pos1.getWorld() == null) return null;
        return switch (type) {
            case CUBOID   -> new CuboidShape(pos1.getWorld(), pos1, pos2);
            case CYLINDER -> new CylinderShape(pos1.getWorld(), pos1, pos2);
        };
    }
}
