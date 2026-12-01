package com.mimistudio.mimiafk.shapes;

import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.entity.Player;

public final class ShapeParticleRenderer {

    private static final Particle PARTICLE = Particle.DUST;
    private static final Particle.DustOptions DUST_ORANGE =
            new Particle.DustOptions(Color.fromRGB(255, 140, 0), 1.2f);
    private static final double STEP = 0.5;

    private ShapeParticleRenderer() {}

    public static void render(Player player, ShapeType shape, Location pos1, Location pos2) {
        if (pos1 == null || pos2 == null) return;
        if (pos1.getWorld() == null || pos2.getWorld() == null) return;
        if (!pos1.getWorld().equals(pos2.getWorld())) return;

        switch (shape) {
            case CUBOID   -> renderCuboid(player, pos1, pos2);
            case CYLINDER -> renderCylinder(player, pos1, pos2);
        }
    }

    public static void renderCuboid(Player player, Location pos1, Location pos2) {
        World world = pos1.getWorld();
        double minX = Math.min(pos1.getBlockX(), pos2.getBlockX());
        double maxX = Math.max(pos1.getBlockX(), pos2.getBlockX()) + 1.0;
        double minY = Math.min(pos1.getBlockY(), pos2.getBlockY());
        double maxY = Math.max(pos1.getBlockY(), pos2.getBlockY()) + 1.0;
        double minZ = Math.min(pos1.getBlockZ(), pos2.getBlockZ());
        double maxZ = Math.max(pos1.getBlockZ(), pos2.getBlockZ()) + 1.0;

        spawnLineX(player, world, minX, maxX, minY, minZ, DUST_ORANGE);
        spawnLineX(player, world, minX, maxX, maxY, minZ, DUST_ORANGE);
        spawnLineX(player, world, minX, maxX, minY, maxZ, DUST_ORANGE);
        spawnLineX(player, world, minX, maxX, maxY, maxZ, DUST_ORANGE);

        spawnLineZ(player, world, minZ, maxZ, minY, minX, DUST_ORANGE);
        spawnLineZ(player, world, minZ, maxZ, maxY, minX, DUST_ORANGE);
        spawnLineZ(player, world, minZ, maxZ, minY, maxX, DUST_ORANGE);
        spawnLineZ(player, world, minZ, maxZ, maxY, maxX, DUST_ORANGE);

        spawnLineY(player, world, minY, maxY, minX, minZ, DUST_ORANGE);
        spawnLineY(player, world, minY, maxY, maxX, minZ, DUST_ORANGE);
        spawnLineY(player, world, minY, maxY, minX, maxZ, DUST_ORANGE);
        spawnLineY(player, world, minY, maxY, maxX, maxZ, DUST_ORANGE);
    }

    private static void spawnAt(Player p, World w, double x, double y, double z, Particle.DustOptions opt) {
        Location loc = new Location(w, x, y, z);
        p.spawnParticle(PARTICLE, loc, 1, 0, 0, 0, 0, opt);
    }

    private static void spawnLineX(Player p, World w, double x0, double x1,
                                   double y, double z, Particle.DustOptions opt) {
        for (double x = x0; x <= x1; x += STEP) {
            spawnAt(p, w, x, y, z, opt);
        }
    }

    private static void spawnLineZ(Player p, World w, double z0, double z1,
                                   double y, double x, Particle.DustOptions opt) {
        for (double z = z0; z <= z1; z += STEP) {
            spawnAt(p, w, x, y, z, opt);
        }
    }

    private static void spawnLineY(Player p, World w, double y0, double y1,
                                   double x, double z, Particle.DustOptions opt) {
        for (double y = y0; y <= y1; y += STEP) {
            spawnAt(p, w, x, y, z, opt);
        }
    }

    public static void renderCylinder(Player player, Location pos1, Location pos2) {
        World world = pos1.getWorld();
        double minX = Math.min(pos1.getBlockX(), pos2.getBlockX());
        double maxX = Math.max(pos1.getBlockX(), pos2.getBlockX()) + 1.0;
        double minZ = Math.min(pos1.getBlockZ(), pos2.getBlockZ());
        double maxZ = Math.max(pos1.getBlockZ(), pos2.getBlockZ()) + 1.0;

        double cx = (minX + maxX) / 2.0;
        double cz = (minZ + maxZ) / 2.0;

        double minY = Math.min(pos1.getBlockY(), pos2.getBlockY());
        double maxY = Math.max(pos1.getBlockY(), pos2.getBlockY()) + 1.0;

        double widthX = (maxX - minX) / 2.0;
        double widthZ = (maxZ - minZ) / 2.0;
        double radius = Math.max(widthX, widthZ);
        if (radius < 0.1) return;

        double angleStep = Math.max(0.05, Math.min(0.25, STEP / radius));

        spawnCircle(player, world, cx, cz, radius, minY, angleStep, DUST_ORANGE);
        spawnCircle(player, world, cx, cz, radius, maxY, angleStep, DUST_ORANGE);
        spawnVerticalLines(player, world, cx, cz, radius, minY, maxY, DUST_ORANGE);
    }

    private static void spawnCircle(Player p, World w, double cx, double cz,
                                    double radius, double y, double angleStep,
                                    Particle.DustOptions opt) {
        for (double angle = 0; angle < 2 * Math.PI; angle += angleStep) {
            double x = cx + radius * Math.cos(angle);
            double z = cz + radius * Math.sin(angle);
            spawnAt(p, w, x, y, z, opt);
        }
    }

    private static void spawnVerticalLines(Player p, World w, double cx, double cz,
                                           double radius, double minY, double maxY,
                                           Particle.DustOptions opt) {
        int lines = 8;
        for (int i = 0; i < lines; i++) {
            double angle = (2 * Math.PI * i) / lines;
            double x = cx + radius * Math.cos(angle);
            double z = cz + radius * Math.sin(angle);
            for (double y = minY; y <= maxY; y += STEP) {
                spawnAt(p, w, x, y, z, opt);
            }
        }
    }
}
