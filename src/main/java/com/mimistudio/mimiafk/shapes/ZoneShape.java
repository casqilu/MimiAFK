package com.mimistudio.mimiafk.shapes;

import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;

public interface ZoneShape {

    ShapeType getType();

    World getWorld();

    boolean contains(Location location);

    Location getCenter();

    Location getClosestOutsideLocation(Location loc);

    void save(FileConfiguration config);

    default boolean hasPermission(Player player, String permission) {
        if (player == null) return false;
        return "default".equalsIgnoreCase(permission) || player.hasPermission(permission);
    }
}
