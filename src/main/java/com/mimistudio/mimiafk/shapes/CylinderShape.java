package com.mimistudio.mimiafk.shapes;

import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.file.FileConfiguration;

public class CylinderShape implements ZoneShape {

    private final World world;
    private final double centerX;
    private final double centerY;
    private final double centerZ;
    private final double radius;
    private final double minY;
    private final double maxY;
    private final double radiusSq;

    public CylinderShape(World world, Location center, double radius, double minY, double maxY) {
        this.world = world;
        this.centerX = center.getBlockX() + 0.5;
        this.centerY = center.getBlockY();
        this.centerZ = center.getBlockZ() + 0.5;
        this.radius = radius;
        this.minY = Math.min(minY, maxY);
        this.maxY = Math.max(minY, maxY) + 1.0;
        this.radiusSq = radius * radius;
    }

    public CylinderShape(World world, Location pos1, Location pos2) {
        this.world = world;
        double minX = Math.min(pos1.getBlockX(), pos2.getBlockX());
        double maxX = Math.max(pos1.getBlockX(), pos2.getBlockX()) + 1.0;
        double minZ = Math.min(pos1.getBlockZ(), pos2.getBlockZ());
        double maxZ = Math.max(pos1.getBlockZ(), pos2.getBlockZ()) + 1.0;

        this.centerX = (minX + maxX) / 2.0;
        this.centerY = Math.min(pos1.getBlockY(), pos2.getBlockY());
        this.centerZ = (minZ + maxZ) / 2.0;

        double widthX = (maxX - minX) / 2.0;
        double widthZ = (maxZ - minZ) / 2.0;
        this.radius = Math.max(widthX, widthZ);
        this.radiusSq = radius * radius;

        this.minY = Math.min(pos1.getBlockY(), pos2.getBlockY());
        this.maxY = Math.max(pos1.getBlockY(), pos2.getBlockY()) + 1.0;
    }

    @Override
    public ShapeType getType() { return ShapeType.CYLINDER; }

    @Override
    public World getWorld() { return world; }

    public double getCenterX() { return centerX; }
    public double getCenterZ() { return centerZ; }
    public double getRadius() { return radius; }
    public double getMinY() { return minY; }
    public double getMaxY() { return maxY; }

    @Override
    public boolean contains(Location location) {
        if (location.getWorld() == null || !location.getWorld().equals(world)) return false;
        double y = location.getY();
        if (y < minY || y > maxY) return false;
        double dx = location.getX() - centerX;
        double dz = location.getZ() - centerZ;
        return dx * dx + dz * dz <= radiusSq;
    }

    @Override
    public Location getCenter() {
        return new Location(world, centerX, (minY + maxY) / 2.0, centerZ);
    }

    @Override
    public Location getClosestOutsideLocation(Location loc) {
        if (loc == null || loc.getWorld() == null || !loc.getWorld().equals(world)) return loc;

        double px = loc.getX();
        double py = loc.getY();
        double pz = loc.getZ();

        double dx = px - centerX;
        double dz = pz - centerZ;
        double dist = Math.sqrt(dx * dx + dz * dz);

        double distToEdge = Math.abs(dist - radius);
        double distToTop = Math.abs(py - maxY);

        double offset = 1.8;

        if (py >= maxY - 0.5 || distToTop < distToEdge) {
            double outY = maxY + offset;
            double norm = dist > 0.0001 ? dist : 1.0;
            double outX = centerX + (dx / norm) * (radius + offset);
            double outZ = centerZ + (dz / norm) * (radius + offset);
            Location outside = loc.clone();
            outside.setX(outX);
            outside.setY(outY);
            outside.setZ(outZ);
            return outside;
        } else {
            double norm = dist > 0.0001 ? dist : 1.0;
            double outX = centerX + (dx / norm) * (radius + offset);
            double outZ = centerZ + (dz / norm) * (radius + offset);
            Location outside = loc.clone();
            outside.setX(outX);
            outside.setY(Math.max(py, maxY + 0.2));
            outside.setZ(outZ);
            return outside;
        }
    }

    @Override
    public void save(FileConfiguration config) {
        config.set("shape", ShapeType.CYLINDER.name());
        config.set("region.world", world.getName());
        config.set("center.x", centerX);
        config.set("center.y", centerY);
        config.set("center.z", centerZ);
        config.set("radius", radius);
        config.set("min-y", minY);
        config.set("max-y", maxY);
    }
}
