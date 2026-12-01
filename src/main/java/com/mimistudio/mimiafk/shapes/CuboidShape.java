package com.mimistudio.mimiafk.shapes;

import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.file.FileConfiguration;

public class CuboidShape implements ZoneShape {

    private final World world;
    private final Location min;
    private final Location max;

    public CuboidShape(World world, Location pos1, Location pos2) {
        this.world = world;
        this.min = pos1;
        this.max = pos2;
    }

    @Override
    public ShapeType getType() { return ShapeType.CUBOID; }

    @Override
    public World getWorld() { return world; }

    public Location getRawMin() { return min; }
    public Location getRawMax() { return max; }

    @Override
    public boolean contains(Location location) {
        if (location.getWorld() == null || !location.getWorld().equals(world)) return false;
        return location.getX() >= Math.min(min.getX(), max.getX()) && location.getX() <= Math.max(min.getX(), max.getX())
                && location.getY() >= Math.min(min.getY(), max.getY()) && location.getY() <= Math.max(min.getY(), max.getY())
                && location.getZ() >= Math.min(min.getZ(), max.getZ()) && location.getZ() <= Math.max(min.getZ(), max.getZ());
    }

    @Override
    public Location getCenter() {
        return new Location(world,
                (min.getX() + max.getX()) / 2.0,
                (min.getY() + max.getY()) / 2.0,
                (min.getZ() + max.getZ()) / 2.0);
    }

    @Override
    public Location getClosestOutsideLocation(Location loc) {
        if (loc == null || loc.getWorld() == null || !loc.getWorld().equals(world)) return loc;

        double minX = Math.min(min.getX(), max.getX());
        double maxX = Math.max(min.getX(), max.getX());
        double minZ = Math.min(min.getZ(), max.getZ());
        double maxZ = Math.max(min.getZ(), max.getZ());
        double minY = Math.min(min.getY(), max.getY());
        double maxY = Math.max(min.getY(), max.getY());

        double px = loc.getX();
        double py = loc.getY();
        double pz = loc.getZ();

        double distMinX = Math.abs(px - minX);
        double distMaxX = Math.abs(px - maxX);
        double distMinZ = Math.abs(pz - minZ);
        double distMaxZ = Math.abs(pz - maxZ);
        double distMaxY = Math.abs(py - maxY);
        double distMinY = Math.abs(py - minY);

        double smallestH = Math.min(Math.min(distMinX, distMaxX), Math.min(distMinZ, distMaxZ));
        double smallestAll = Math.min(smallestH, Math.min(distMaxY, distMinY));

        double offset = 1.8;
        double outX = px, outY = py, outZ = pz;

        if (py >= maxY - 0.5 || Double.compare(smallestAll, distMaxY) == 0) {
            outY = maxY + offset;
            double cx = (minX + maxX) / 2.0;
            double cz = (minZ + maxZ) / 2.0;
            outX = px >= cx ? maxX + offset : minX - offset;
            outZ = pz >= cz ? maxZ + offset : minZ - offset;
        } else if (Double.compare(smallestAll, distMinX) == 0) {
            outX = minX - offset;
        } else if (Double.compare(smallestAll, distMaxX) == 0) {
            outX = maxX + offset;
        } else if (Double.compare(smallestAll, distMinZ) == 0) {
            outZ = minZ - offset;
        } else if (Double.compare(smallestAll, distMaxZ) == 0) {
            outZ = maxZ + offset;
        } else {
            outY = minY - offset;
        }

        Location outside = loc.clone();
        outside.setX(outX);
        outside.setY(outY);
        outside.setZ(outZ);
        return outside;
    }

    @Override
    public void save(FileConfiguration config) {
        config.set("shape", ShapeType.CUBOID.name());
        config.set("region.world", world.getName());
        config.set("region.min.x", min.getX());
        config.set("region.min.y", min.getY());
        config.set("region.min.z", min.getZ());
        config.set("region.max.x", max.getX());
        config.set("region.max.y", max.getY());
        config.set("region.max.z", max.getZ());
    }
}
