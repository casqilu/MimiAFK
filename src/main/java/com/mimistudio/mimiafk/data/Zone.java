package com.mimistudio.mimiafk.data;

import com.mimistudio.mimiafk.shapes.ZoneShape;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

public class Zone {

    private String name;
    private String permission;
    private long rewardInterval;
    private long voidsInterval;
    private String voidsPerIntervalExpression;
    private double minimumVoidsPerInterval;
    private double maximumVoidsPerInterval;
    private List<Reward> rewards;

    private ZoneShape shape;

    public Zone(String name, World world, Location min, Location max, long rewardInterval,
                long voidsInterval, double voidsPerInterval, List<Reward> rewards) {
        this(name, world, "default", min, max, rewardInterval, voidsInterval, formatSingleValue(voidsPerInterval), rewards);
    }

    public Zone(String name, World world, Location min, Location max, long rewardInterval,
                long voidsInterval, String voidsPerIntervalExpression, List<Reward> rewards) {
        this(name, world, "default", min, max, rewardInterval, voidsInterval, voidsPerIntervalExpression, rewards);
    }

    public Zone(String name, World world, String permission, Location min, Location max, long rewardInterval,
                long voidsInterval, String voidsPerIntervalExpression, List<Reward> rewards) {
        this.name = name;
        this.permission = permission == null || permission.isBlank() ? "default" : permission;
        this.rewardInterval = rewardInterval;
        this.voidsInterval = voidsInterval;
        setVoidsPerIntervalExpression(voidsPerIntervalExpression);
        this.rewards = rewards != null ? rewards : new ArrayList<>();

        com.mimistudio.mimiafk.shapes.CuboidShape cuboid = new com.mimistudio.mimiafk.shapes.CuboidShape(world, min, max);
        this.shape = cuboid;
    }

    public Zone(String name, String permission, ZoneShape shape, long rewardInterval,
                long voidsInterval, String voidsPerIntervalExpression, List<Reward> rewards) {
        this.name = name;
        this.permission = permission == null || permission.isBlank() ? "default" : permission;
        this.shape = shape;
        this.rewardInterval = rewardInterval;
        this.voidsInterval = voidsInterval;
        setVoidsPerIntervalExpression(voidsPerIntervalExpression);
        this.rewards = rewards != null ? rewards : new ArrayList<>();
    }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public World getWorld() { return shape != null ? shape.getWorld() : null; }

    public String getPermission() { return permission; }
    public void setPermission(String permission) { this.permission = permission == null || permission.isBlank() ? "default" : permission; }

    public Location getMin() {
        if (shape instanceof com.mimistudio.mimiafk.shapes.CuboidShape c) return c.getRawMin();
        return getCenter();
    }
    public void setMin(Location min) {
        if (shape instanceof com.mimistudio.mimiafk.shapes.CuboidShape c)
            this.shape = new com.mimistudio.mimiafk.shapes.CuboidShape(c.getWorld(), min, c.getRawMax());
    }
    public Location getMax() {
        if (shape instanceof com.mimistudio.mimiafk.shapes.CuboidShape c) return c.getRawMax();
        return getCenter();
    }
    public void setMax(Location max) {
        if (shape instanceof com.mimistudio.mimiafk.shapes.CuboidShape c)
            this.shape = new com.mimistudio.mimiafk.shapes.CuboidShape(c.getWorld(), c.getRawMin(), max);
    }

    public ZoneShape getShape() { return shape; }
    public void setShape(ZoneShape shape) { this.shape = shape; }

    public long getRewardInterval() { return rewardInterval; }
    public void setRewardInterval(long rewardInterval) { this.rewardInterval = rewardInterval; }
    public long getVoidsInterval() { return voidsInterval; }
    public void setVoidsInterval(long voidsInterval) { this.voidsInterval = voidsInterval; }
    public double getVoidsPerInterval() { return minimumVoidsPerInterval; }
    public void setVoidsPerInterval(double value) { setVoidsPerIntervalExpression(formatSingleValue(value)); }
    public String getVoidsPerIntervalExpression() { return voidsPerIntervalExpression; }

    public void setVoidsPerIntervalExpression(String expression) {
        String normalized = normalizeExpression(expression);
        double[] bounds = parseExpression(normalized);
        voidsPerIntervalExpression = normalized;
        minimumVoidsPerInterval = bounds[0];
        maximumVoidsPerInterval = bounds[1];
    }

    public double rollVoidsPerInterval() {
        if (Double.compare(minimumVoidsPerInterval, maximumVoidsPerInterval) == 0) return minimumVoidsPerInterval;
        if (isWholeNumber(minimumVoidsPerInterval) && isWholeNumber(maximumVoidsPerInterval)) {
            return ThreadLocalRandom.current().nextLong((long) minimumVoidsPerInterval, (long) maximumVoidsPerInterval + 1L);
        }
        return ThreadLocalRandom.current().nextDouble(minimumVoidsPerInterval, maximumVoidsPerInterval);
    }

    public List<Reward> getRewards() { return rewards; }
    public void setRewards(List<Reward> rewards) { this.rewards = rewards; }

    public boolean isInZone(Location location) {
        return shape != null && shape.contains(location);
    }

    public boolean hasPermission(Player player) {
        if (player == null) return false;
        return "default".equalsIgnoreCase(permission) || player.hasPermission(permission);
    }

    public Location getCenter() {
        return shape != null ? shape.getCenter() : null;
    }

    public Location getClosestOutsideLocation(Location loc) {
        return shape != null ? shape.getClosestOutsideLocation(loc) : loc;
    }

    public static class Reward {
        private double chance;
        private List<String> messages;
        private List<String> commands;

        public Reward(double chance, List<String> commands) {
            this(chance, new ArrayList<>(), commands);
        }

        public Reward(double chance, List<String> messages, List<String> commands) {
            this.chance = chance;
            this.messages = messages != null ? messages : new ArrayList<>();
            this.commands = commands != null ? commands : new ArrayList<>();
        }

        public double getChance() { return chance; }
        public void setChance(double chance) { this.chance = chance; }
        public List<String> getMessages() { return messages; }
        public void setMessages(List<String> messages) { this.messages = messages != null ? messages : new ArrayList<>(); }
        public List<String> getCommands() { return commands; }
        public void setCommands(List<String> commands) { this.commands = commands != null ? commands : new ArrayList<>(); }
    }

    private static String normalizeExpression(String expression) {
        String trimmed = expression == null ? "" : expression.trim();
        return trimmed.isEmpty() ? "1" : trimmed.replaceAll("\\s+", "");
    }

    private static double[] parseExpression(String expression) {
        try {
            if (expression.contains("-")) {
                String[] parts = expression.split("\\s*-\\s*", 2);
                double first = Double.parseDouble(parts[0]);
                double second = Double.parseDouble(parts[1]);
                return new double[]{Math.min(first, second), Math.max(first, second)};
            }
            double value = Double.parseDouble(expression);
            return new double[]{value, value};
        } catch (Exception ignored) {
            return new double[]{1.0, 1.0};
        }
    }

    private static boolean isWholeNumber(double value) { return Math.abs(value - Math.rint(value)) < 1.0E-9; }
    private static String formatSingleValue(double value) { return isWholeNumber(value) ? String.valueOf((long) value) : String.valueOf(value); }
}
