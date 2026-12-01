package com.mimistudio.mimiafk.managers;

import com.mimistudio.mimiafk.MimiAFK;
import com.mimistudio.mimiafk.data.Zone;
import com.mimistudio.mimiafk.shapes.CuboidShape;
import com.mimistudio.mimiafk.shapes.CylinderShape;
import com.mimistudio.mimiafk.shapes.ShapeType;
import com.mimistudio.mimiafk.shapes.ZoneShape;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ZoneManager {

    private final MimiAFK plugin;
    private final Map<String, Zone> zones = new HashMap<>();
    private final File zonesFolder;

    public ZoneManager(MimiAFK plugin) {
        this.plugin = plugin;
        this.zonesFolder = new File(plugin.getDataFolder(), "zones");
        if (!zonesFolder.exists()) {
            zonesFolder.mkdirs();
        }
        loadZones();
    }

    public void loadZones() {
        zones.clear();
        File[] files = zonesFolder.listFiles((dir, name) -> name.endsWith(".yml"));
        if (files == null) return;

        for (File file : files) {
            try {
                FileConfiguration config = YamlConfiguration.loadConfiguration(file);
                String name = config.getString("name", file.getName().replace(".yml", ""));
                String permission = config.getString("region.permission", "default");

                ShapeType shapeType = ShapeType.fromString(config.getString("shape", "CUBOID"));
                ZoneShape shape = loadShape(config, shapeType, name);
                if (shape == null) continue;

                long rewardInterval = config.getLong("reward-interval", 600);
                long voidsInterval = config.getLong("voids-interval", 60);
                String voidsPerInterval = getVoidsPerIntervalExpression(config);

                List<Zone.Reward> rewards = new ArrayList<>();
                ConfigurationSection rewardsSection = config.getConfigurationSection("rewards");
                if (rewardsSection != null) {
                    for (String key : rewardsSection.getKeys(false)) {
                        ConfigurationSection rewardSection = rewardsSection.getConfigurationSection(key);
                        double chance = rewardSection.getDouble("chance");
                        List<String> messages = new ArrayList<>();
                        if (rewardSection.isList("message")) {
                            messages = rewardSection.getStringList("message");
                        } else if (rewardSection.isString("message")) {
                            String msg = rewardSection.getString("message");
                            if (msg != null && !msg.trim().isEmpty()) {
                                messages.add(msg);
                            }
                        }
                        List<String> commands = rewardSection.getStringList("commands");
                        rewards.add(new Zone.Reward(chance, messages, commands));
                    }
                }

                zones.put(name.toLowerCase(), new Zone(name, permission, shape, rewardInterval, voidsInterval, voidsPerInterval, rewards));
                plugin.getLogger().info("Loaded zone: " + name + " (" + shapeType + ")");
            } catch (Exception e) {
                e.printStackTrace();
            }
        }
    }

    private ZoneShape loadShape(FileConfiguration config, ShapeType shapeType, String zoneName) {

        if (shapeType == ShapeType.CUBOID) {
            String worldName = config.getString("region.world");
            World world = plugin.getServer().getWorld(worldName);
            if (world == null) {
                plugin.getLogger().warning("World " + worldName + " not found for zone " + zoneName);
                return null;
            }
            Location min = new Location(world,
                    config.getDouble("region.min.x"),
                    config.getDouble("region.min.y"),
                    config.getDouble("region.min.z"));
            Location max = new Location(world,
                    config.getDouble("region.max.x"),
                    config.getDouble("region.max.y"),
                    config.getDouble("region.max.z"));
            return new CuboidShape(world, min, max);
        }

        if (shapeType == ShapeType.CYLINDER) {
            String worldName = config.getString("region.world");
            World world = plugin.getServer().getWorld(worldName);
            if (world == null) {
                plugin.getLogger().warning("World " + worldName + " not found for zone " + zoneName);
                return null;
            }
            double cx = config.getDouble("center.x");
            double cy = config.getDouble("center.y");
            double cz = config.getDouble("center.z");
            double radius = config.getDouble("radius");
            double minY = config.getDouble("min-y");
            double maxY = config.getDouble("max-y");
            Location center = new Location(world, cx, cy, cz);
            return new CylinderShape(world, center, radius, minY, maxY);
        }

        plugin.getLogger().warning("Unknown shape type '" + shapeType + "' for zone " + zoneName + "; defaulting to CUBOID");
        return null;
    }

    public void saveZone(Zone zone) {
        File file = new File(zonesFolder, zone.getName().toLowerCase() + ".yml");
        FileConfiguration config = YamlConfiguration.loadConfiguration(file);

        config.options().header(
                "=======================================\n" +
                " MimiAFK Zone Configuration File\n" +
                "=======================================\n" +
                "\n" +
                " zone-name: The internal name of this zone\n" +
                " shape: CUBOID or CYLINDER\n" +
                "\n" +
                " region: For CUBOID – min/max corners; world is always here.\n" +
                "         For CYLINDER – world only (center stored separately).\n" +
                "   permission: Permission required to enter (use 'default' for everyone)\n" +
                "\n" +
                " reward-interval: Seconds between reward executions\n" +
                " voids-interval:  Seconds between voids being earned\n" +
                " voids-per-interval: Fixed value or range (e.g. 1-5)\n" +
                "\n" +
                " rewards: chance + commands; use <player> as placeholder\n" +
                "\n"
        );

        config.set("name", zone.getName());
        config.set("region.permission", zone.getPermission());
        config.set("reward-interval", zone.getRewardInterval());
        config.set("voids-interval", zone.getVoidsInterval());
        config.set("voids-per-interval", zone.getVoidsPerIntervalExpression());

        zone.getShape().save(config);

        if (zone.getRewards().isEmpty()) {
            List<String> defaultReward1Commands = new ArrayList<>();
            defaultReward1Commands.add("give <player> diamond 1");
            zone.getRewards().add(new Zone.Reward(50.0, defaultReward1Commands));

            List<String> defaultReward2Commands = new ArrayList<>();
            defaultReward2Commands.add("eco give <player> 500");
            zone.getRewards().add(new Zone.Reward(100.0, defaultReward2Commands));
        }

        for (int i = 0; i < zone.getRewards().size(); i++) {
            Zone.Reward reward = zone.getRewards().get(i);
            config.set("rewards." + i + ".chance", reward.getChance());
            if (reward.getMessages() != null && !reward.getMessages().isEmpty()) {
                if (reward.getMessages().size() == 1) {
                    config.set("rewards." + i + ".message", reward.getMessages().get(0));
                } else {
                    config.set("rewards." + i + ".message", reward.getMessages());
                }
            } else {
                config.set("rewards." + i + ".message", null);
            }
            config.set("rewards." + i + ".commands", reward.getCommands());
        }

        try {
            config.save(file);
        } catch (IOException e) {
            e.printStackTrace();
        }
        zones.put(zone.getName().toLowerCase(), zone);
    }

    public void deleteZone(String name) {
        File file = new File(zonesFolder, name.toLowerCase() + ".yml");
        if (file.exists()) {
            file.delete();
        }
        zones.remove(name.toLowerCase());
    }

    public Zone getZone(String name) {
        return zones.get(name.toLowerCase());
    }

    public Zone getZoneAt(Location loc) {
        for (Zone zone : zones.values()) {
            if (zone.isInZone(loc)) {
                return zone;
            }
        }
        return null;
    }

    public Map<String, Zone> getZones() {
        return zones;
    }

    private String getVoidsPerIntervalExpression(FileConfiguration config) {
        Object rawValue = config.get("voids-per-interval");
        if (rawValue instanceof String stringValue && !stringValue.trim().isEmpty()) {
            return stringValue.trim();
        }
        return String.valueOf(config.getDouble("voids-per-interval", 1.0));
    }
}
