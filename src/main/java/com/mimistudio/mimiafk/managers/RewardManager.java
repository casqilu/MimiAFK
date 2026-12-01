package com.mimistudio.mimiafk.managers;

import com.mimistudio.mimiafk.MimiAFK;
import com.mimistudio.mimiafk.data.Zone;
import com.mimistudio.mimiafk.utils.CommandPlaceholderUtils;
import com.mimistudio.mimiafk.utils.ColorUtils;
import com.mimistudio.mimiafk.utils.FormatUtils;
import com.mimistudio.mimiafk.utils.PlaceholderUtils;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.Sound;
import org.bukkit.boss.BarColor;
import org.bukkit.boss.BarStyle;
import org.bukkit.boss.BossBar;
import org.bukkit.entity.Player;
import org.bukkit.util.Vector;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public class RewardManager {

    private final MimiAFK plugin;
    private final Map<UUID, BossBar> bossBars = new HashMap<>();
    private final Map<UUID, Long> rewardTimeLeft = new HashMap<>();
    private final Map<UUID, Long> voidsTimeLeft = new HashMap<>();
    private final Map<UUID, Long> enterTime = new HashMap<>();
    private final Map<UUID, Zone> currentZone = new HashMap<>();
    private final Map<UUID, Long> lastTickTime = new HashMap<>();
    private final Map<UUID, Long> trackedAfkMillis = new HashMap<>();
    private final Map<UUID, Long> afkTitleStartTime = new HashMap<>();
    private final Map<UUID, Integer> lastAfkTitleUpdateTick = new HashMap<>();
    private final Map<UUID, Long> afkActionBarStartTime = new HashMap<>();
    private final Map<UUID, Integer> lastAfkActionBarUpdateTick = new HashMap<>();
    private final Set<UUID> ipLimitNotified = new HashSet<>();
    private final Set<UUID> zonePermissionNotified = new HashSet<>();

    public RewardManager(MimiAFK plugin) {
        this.plugin = plugin;
        startTask();
    }

    public void cleanup() {
        flushAllTrackedTimes();
        for (BossBar bar : bossBars.values()) {
            bar.removeAll();
        }
        bossBars.clear();
        currentZone.clear();
        rewardTimeLeft.clear();
        voidsTimeLeft.clear();
        enterTime.clear();
        lastTickTime.clear();
        trackedAfkMillis.clear();
        afkTitleStartTime.clear();
        lastAfkTitleUpdateTick.clear();
        afkActionBarStartTime.clear();
        lastAfkActionBarUpdateTick.clear();
        ipLimitNotified.clear();
        zonePermissionNotified.clear();
    }

    private void startTask() {
        com.mimistudio.mimiafk.utils.SchedulerUtils.runAsyncTimer(plugin, () -> {
            for (Player player : Bukkit.getOnlinePlayers()) {
                com.mimistudio.mimiafk.utils.SchedulerUtils.runOnPlayerRegion(plugin, player, () -> {
                    if (player.isOnline()) {
                        checkPlayer(player);
                    }
                });
            }
        }, 0L, 1L);
    }

    private void checkPlayer(Player player) {
        UUID uuid = player.getUniqueId();
        Zone zone = plugin.getZoneManager().getZoneAt(player.getLocation());

        if (zone != null) {
            if (!hasZonePermission(player, zone)) {
                if (currentZone.containsKey(uuid)) {
                    onLeaveZone(player);
                }
                repelPlayerFromZone(player, zone, null, player.getLocation());
                return;
            }
            if (!currentZone.containsKey(uuid) || !currentZone.get(uuid).equals(zone)) {
                if (!canEnterZone(player, zone)) {
                    if (ipLimitNotified.add(uuid)) {
                        player.sendMessage(plugin.getMessageManager().getMessage("afk-ip-limit"));
                    }
                    return;
                }
                onEnterZone(player, zone);
            }
            updatePlayerZone(player, zone);
        } else {
            ipLimitNotified.remove(uuid);
            zonePermissionNotified.remove(uuid);
            if (currentZone.containsKey(uuid)) {
                onLeaveZone(player);
            }
        }
    }

    public void repelPlayerFromZone(Player player, Zone zone, Location from, Location to) {
        Location safeLoc = null;
        if (from != null && !zone.isInZone(from)) {
            safeLoc = from.clone();
        } else {
            Location ref = to != null ? to : player.getLocation();
            safeLoc = zone.getClosestOutsideLocation(ref);
        }

        player.setVelocity(new Vector(0, 0, 0));
        player.teleport(safeLoc);

        Vector push = safeLoc.toVector().subtract(zone.getCenter().toVector());
        push.setY(0);
        if (push.lengthSquared() > 0.0001) {
            push.normalize();
        } else {
            push = new Vector(1.0, 0, 0);
        }

        double maxY = zone.getCenter().getY();
        if (zone.getShape() instanceof com.mimistudio.mimiafk.shapes.CuboidShape c) {
            maxY = Math.max(c.getRawMin().getY(), c.getRawMax().getY());
        } else if (zone.getShape() instanceof com.mimistudio.mimiafk.shapes.CylinderShape cyl) {
            maxY = cyl.getMaxY();
        }

        if (safeLoc.getY() >= maxY - 0.2) {

            push.multiply(1.8);
            push.setY(0.4);
        } else {

            push.multiply(1.5);
            push.setY(0.2);
        }

        player.setVelocity(push);
        sendNoPermissionMessage(player);
    }

    public void sendNoPermissionMessage(Player player) {
        UUID uuid = player.getUniqueId();
        if (zonePermissionNotified.add(uuid)) {
            player.sendMessage(plugin.getMessageManager().getMessage("zone-no-permission"));

            if (plugin.getConfig().getBoolean("titles.enabled", true)) {
                String titleStr = ColorUtils.color(plugin.getConfig().getString("titles.no-permission.title", "&c&lNO PERMISSION"));
                String subTitleStr = ColorUtils.color(plugin.getConfig().getString("titles.no-permission.subtitle", "&fYou do not have permission for this AFK zone"));
                int fadeIn = plugin.getConfig().getInt("titles.no-permission.fade-in", 5);
                int stay = plugin.getConfig().getInt("titles.no-permission.stay", 35);
                int fadeOut = plugin.getConfig().getInt("titles.no-permission.fade-out", 5);
                player.sendTitle(titleStr, subTitleStr, fadeIn, stay, fadeOut);
            }

            playConfiguredSound(player, "sounds.no-permission", "ENTITY_BAT_TAKEOFF");
        }
    }

    private boolean canEnterZone(Player player, Zone zone) {
        if (player.hasPermission("mimiafk.bypass.iplimit")) {
            return true;
        }
        int limit = plugin.getConfig().getInt("settings.max-users-per-ip-per-afk-zone", 1);
        if (limit <= 0 || player.getAddress() == null || player.getAddress().getAddress() == null) {
            return true;
        }

        String address = player.getAddress().getAddress().getHostAddress();
        int usersInZone = 0;
        for (Map.Entry<UUID, Zone> entry : currentZone.entrySet()) {
            if (!zone.equals(entry.getValue())) {
                continue;
            }

            Player other = plugin.getServer().getPlayer(entry.getKey());
            if (other != null && other.getAddress() != null && other.getAddress().getAddress() != null
                    && address.equals(other.getAddress().getAddress().getHostAddress())) {
                usersInZone++;
            }
        }
        return usersInZone < limit;
    }

    public boolean hasZonePermission(Player player, Zone zone) {
        return zone != null && zone.hasPermission(player);
    }

    private void onEnterZone(Player player, Zone zone) {
        UUID uuid = player.getUniqueId();
        currentZone.put(uuid, zone);
        rewardTimeLeft.put(uuid, zone.getRewardInterval() * 1000L);
        voidsTimeLeft.put(uuid, zone.getVoidsInterval() * 1000L);
        enterTime.put(uuid, System.currentTimeMillis());
        lastTickTime.put(uuid, System.currentTimeMillis());
        trackedAfkMillis.put(uuid, 0L);
        long titleDelayMillis = Math.max(0L, plugin.getConfig().getLong("afk-title.delay-ticks", 40L)) * 50L;
        afkTitleStartTime.put(uuid, System.currentTimeMillis() + titleDelayMillis);
        lastAfkTitleUpdateTick.remove(uuid);
        long actionBarDelayMillis = Math.max(0L, getActionBarLong("delay-ticks", 0L)) * 50L;
        afkActionBarStartTime.put(uuid, System.currentTimeMillis() + actionBarDelayMillis);
        lastAfkActionBarUpdateTick.remove(uuid);
        ipLimitNotified.remove(uuid);
        zonePermissionNotified.remove(uuid);

        if (plugin.getConfig().getBoolean("bossbar.enabled", true)) {
            try {
                BarColor color = BarColor.valueOf(plugin.getConfig().getString("bossbar.color", "PINK"));
                BarStyle style = BarStyle.valueOf(plugin.getConfig().getString("bossbar.style", "SOLID"));
                BossBar bossBar = Bukkit.createBossBar(
                        ColorUtils.color(plugin.getConfig().getString("bossbar.title", "&d&lAFK Zone &8| &f{time}")),
                        color,
                        style
                );
                bossBar.addPlayer(player);
                bossBars.put(uuid, bossBar);
                updateBossBar(player, zone, zone.getRewardInterval());
            } catch (IllegalArgumentException e) {
                BossBar bossBar = Bukkit.createBossBar(
                        ColorUtils.color("&d&lAFK Zone &8| &f{time}"),
                        BarColor.PINK,
                        BarStyle.SOLID
                );
                bossBar.addPlayer(player);
                bossBars.put(uuid, bossBar);
                updateBossBar(player, zone, zone.getRewardInterval());
            }
        }

        playConfiguredSound(player, "sounds.enter", "ENTITY_PLAYER_LEVELUP");

        if (plugin.getConfig().getBoolean("titles.enabled", true)) {
            String titleStr = ColorUtils.color(plugin.getConfig().getString("titles.enter.title", "&a&lAFK Zone!"));
            String subTitleStr = ColorUtils.color(plugin.getConfig().getString("titles.enter.subtitle", "&fYou are now earning rewards!"));
            int fadeIn = plugin.getConfig().getInt("titles.enter.fade-in", 10);
            int stay = plugin.getConfig().getInt("titles.enter.stay", 60);
            int fadeOut = plugin.getConfig().getInt("titles.enter.fade-out", 10);
            player.sendTitle(titleStr, subTitleStr, fadeIn, stay, fadeOut);
        }

        String msg = plugin.getMessageManager().getMessage("zone-enter-message");
        player.sendMessage(ColorUtils.color(msg));
    }

    private void onLeaveZone(Player player) {
        UUID uuid = player.getUniqueId();
        Zone zone = currentZone.get(uuid);
        accumulateSessionTime(uuid);
        flushTrackedTime(uuid);
        long timeStayed = System.currentTimeMillis() - enterTime.getOrDefault(uuid, System.currentTimeMillis());
        String timeStayedFormatted = formatMillis(timeStayed);

        BossBar bossBar = bossBars.remove(uuid);
        if (bossBar != null) {
            bossBar.removeAll();
        }

        currentZone.remove(uuid);
        rewardTimeLeft.remove(uuid);
        voidsTimeLeft.remove(uuid);
        enterTime.remove(uuid);
        lastTickTime.remove(uuid);
        trackedAfkMillis.remove(uuid);
        afkTitleStartTime.remove(uuid);
        lastAfkTitleUpdateTick.remove(uuid);
        afkActionBarStartTime.remove(uuid);
        lastAfkActionBarUpdateTick.remove(uuid);
        if (isActionBarEnabled()) {
            sendActionBar(player, "");
        }
        ipLimitNotified.remove(uuid);
        zonePermissionNotified.remove(uuid);

        playConfiguredSound(player, "sounds.leave", "ENTITY_ENDERMAN_TELEPORT");

        if (plugin.getConfig().getBoolean("titles.enabled", true)) {
            String titleStr = ColorUtils.color(plugin.getConfig().getString("titles.leave.title", "&c&lLeft AFK Zone"));
            String subTitleStr = ColorUtils.color(plugin.getConfig().getString("titles.leave.subtitle", "&fYou were there for {time_stayed}"));
            subTitleStr = subTitleStr.replace("{time_stayed}", timeStayedFormatted);
            int fadeIn = plugin.getConfig().getInt("titles.leave.fade-in", 10);
            int stay = plugin.getConfig().getInt("titles.leave.stay", 60);
            int fadeOut = plugin.getConfig().getInt("titles.leave.fade-out", 10);
            player.sendTitle(titleStr, subTitleStr, fadeIn, stay, fadeOut);
        }

        String msg = plugin.getMessageManager().getMessage("zone-leave-message");
        msg = msg.replace("{time_stayed}", timeStayedFormatted);
        player.sendMessage(ColorUtils.color(msg));
    }

    private void updatePlayerZone(Player player, Zone zone) {
        UUID uuid = player.getUniqueId();
        long currentTime = System.currentTimeMillis();
        long deltaTime = currentTime - lastTickTime.getOrDefault(uuid, currentTime);
        lastTickTime.put(uuid, currentTime);
        trackedAfkMillis.merge(uuid, Math.max(deltaTime, 0L), Long::sum);

        long adjustedDeltaTime = deltaTime;

        long newRewardTime = rewardTimeLeft.getOrDefault(uuid, zone.getRewardInterval() * 1000L) - adjustedDeltaTime;
        long newVoidsTime = voidsTimeLeft.getOrDefault(uuid, zone.getVoidsInterval() * 1000L) - adjustedDeltaTime;

        if (newRewardTime <= 0) {
            giveRewards(player, zone);
            newRewardTime = zone.getRewardInterval() * 1000L;
        }

        if (newVoidsTime <= 0) {
            giveVoids(player, zone);
            newVoidsTime = zone.getVoidsInterval() * 1000L;
        }

        rewardTimeLeft.put(uuid, newRewardTime);
        voidsTimeLeft.put(uuid, newVoidsTime);

        updateBossBar(player, zone, newRewardTime / 1000);
        updateAfkTitle(player, newRewardTime / 1000);
        updateAfkActionBar(player, zone, newRewardTime / 1000);
    }

    private void updateBossBar(Player player, Zone zone, long timeLeftSeconds) {
        BossBar bossBar = bossBars.get(player.getUniqueId());
        if (bossBar == null) return;

        String title = ColorUtils.color(PlaceholderUtils.parse(player,
                plugin.getConfig().getString("bossbar.title", "&d&lAFK Zone &8| &f{time}")));
        title = title.replace("{time}", formatSeconds(timeLeftSeconds));

        bossBar.setTitle(title);
        double progress = Math.max(0, Math.min(1, (double) timeLeftSeconds / zone.getRewardInterval()));
        bossBar.setProgress(progress);
    }

    private void updateAfkTitle(Player player, long timeLeftSeconds) {
        if (!plugin.getConfig().getBoolean("afk-title.enabled", true)) {
            return;
        }

        long now = System.currentTimeMillis();
        UUID uuid = player.getUniqueId();
        if (now < afkTitleStartTime.getOrDefault(uuid, now)) {
            return;
        }

        int currentTick = getCurrentTick();
        int intervalTicks = (int) Math.max(1L, plugin.getConfig().getLong("afk-title.update-interval-ticks", 5L));
        int lastUpdate = lastAfkTitleUpdateTick.getOrDefault(uuid, 0);
        if (currentTick - lastUpdate < intervalTicks && currentTick >= lastUpdate) {
            return;
        }
        lastAfkTitleUpdateTick.put(uuid, currentTick);

        long displayedSeconds = Math.max(0L, timeLeftSeconds);

        String title = PlaceholderUtils.parse(player, plugin.getConfig().getString("afk-title.title", "&c✦ &6&lYOU ARE AFK &c✦"))
                .replace("{time}", formatSeconds(displayedSeconds));
        String subtitle = PlaceholderUtils.parse(player, plugin.getConfig().getString("afk-title.subtitle", "&eNext reward in: &d{time}"))
                .replace("{time}", formatSeconds(displayedSeconds));
        int fadeIn = plugin.getConfig().getInt("afk-title.fade-in", 0);
        int stay = plugin.getConfig().getInt("afk-title.stay", 25);
        int fadeOut = plugin.getConfig().getInt("afk-title.fade-out", 0);
        player.sendTitle(ColorUtils.color(title), ColorUtils.color(subtitle), fadeIn, stay, fadeOut);
    }

    private boolean isActionBarEnabled() {
        return plugin.getConfig().getBoolean("actionbar.enabled",
                plugin.getConfig().getBoolean("action-bar.enabled", false));
    }

    private String getActionBarString(String key, String def) {
        String val = plugin.getConfig().getString("actionbar." + key);
        if (val == null) {
            val = plugin.getConfig().getString("action-bar." + key, def);
        }
        return val != null ? val : def;
    }

    private long getActionBarLong(String key, long def) {
        if (plugin.getConfig().contains("actionbar." + key)) {
            return plugin.getConfig().getLong("actionbar." + key);
        }
        return plugin.getConfig().getLong("action-bar." + key, def);
    }

    private void updateAfkActionBar(Player player, Zone zone, long timeLeftSeconds) {
        if (!isActionBarEnabled()) {
            return;
        }

        long now = System.currentTimeMillis();
        UUID uuid = player.getUniqueId();
        if (now < afkActionBarStartTime.getOrDefault(uuid, now)) {
            return;
        }

        int currentTick = getCurrentTick();
        int intervalTicks = (int) Math.max(1L, getActionBarLong("update-interval-ticks", 5L));
        int lastUpdate = lastAfkActionBarUpdateTick.getOrDefault(uuid, 0);
        if (currentTick - lastUpdate < intervalTicks && currentTick >= lastUpdate) {
            return;
        }
        lastAfkActionBarUpdateTick.put(uuid, currentTick);

        long displayedSeconds = Math.max(0L, timeLeftSeconds);

        String message = getActionBarString("message", "&eNext reward in: &d{time}");
        message = message.replace("{time}", formatSeconds(displayedSeconds))
                .replace("{seconds}", String.valueOf(displayedSeconds));
        if (zone != null) {
            message = message.replace("{zone}", zone.getName());
        }
        message = PlaceholderUtils.parse(player, message);

        sendActionBar(player, message);
    }

    private void sendActionBar(Player player, String message) {
        if (player == null || !player.isOnline()) {
            return;
        }
        String colored = ColorUtils.color(message);
        try {
            player.sendActionBar(LegacyComponentSerializer.legacySection().deserialize(colored));
            return;
        } catch (Throwable ignored) {}
        try {
            player.sendActionBar(colored);
        } catch (Throwable ignored) {}
    }

    private int getCurrentTick() {
        try {
            return Bukkit.getCurrentTick();
        } catch (Throwable ignored) {
            return (int) (System.currentTimeMillis() / 50L);
        }
    }

    private void playConfiguredSound(Player player, String path, String def) {
        if (!plugin.getConfig().getBoolean("sounds.enabled", true)) {
            return;
        }
        String soundName = plugin.getConfig().getString(path, def);
        if (soundName == null || soundName.isBlank()) {
            return;
        }
        try {
            String trimmed = soundName.trim();
            Sound sound = resolveSound(trimmed);
            if (sound != null) {
                player.playSound(player.getLocation(), sound, 1.0f, 1.0f);
            } else {
                String keyName = trimmed.toLowerCase(Locale.ROOT);
                if (!keyName.contains(".") && !keyName.contains(":")) {
                    keyName = keyName.replace('_', '.');
                }
                player.playSound(player.getLocation(), keyName, 1.0f, 1.0f);
            }
        } catch (Throwable ignored) {}
    }

    private Sound resolveSound(String raw) {
        String normalized = raw.toLowerCase(Locale.ROOT);
        NamespacedKey directKey = NamespacedKey.fromString(
                normalized.contains(":") || normalized.contains(".") ? normalized : normalized.replace('_', '.')
        );
        if (directKey != null) {
            Sound byKey = Registry.SOUNDS.get(directKey);
            if (byKey != null) {
                return byKey;
            }
        }

        for (Sound candidate : Registry.SOUNDS) {
            NamespacedKey candidateKey = null;
            try {
                candidateKey = Registry.SOUNDS.getKey(candidate);
            } catch (Throwable ignored) {
                try {
                    candidateKey = candidate.getKey();
                } catch (Throwable ignored2) {}
            }
            if (candidateKey != null && candidateKey.getKey().replace('.', '_').equalsIgnoreCase(raw)) {
                return candidate;
            }
        }
        return null;
    }

    private String formatSeconds(long seconds) {
        long mins = seconds / 60;
        long secs = seconds % 60;
        return String.format("%02d:%02d", mins, secs);
    }

    private String formatMillis(long ms) {
        long totalSeconds = ms / 1000;
        long hours = totalSeconds / 3600;
        long minutes = (totalSeconds % 3600) / 60;
        long seconds = totalSeconds % 60;
        if (hours > 0) {
            return String.format("%d %s %d %s %d %s", hours, getTimeUnit("hour", hours), minutes, getTimeUnit("minute", minutes), seconds, getTimeUnit("second", seconds));
        } else if (minutes > 0) {
            return String.format("%d %s %d %s", minutes, getTimeUnit("minute", minutes), seconds, getTimeUnit("second", seconds));
        } else {
            return String.format("%d %s", seconds, getTimeUnit("second", seconds));
        }
    }

    private String getTimeUnit(String unit, long amount) {
        String key = amount == 1 ? unit : unit + "s";
        return plugin.getMessageManager().getNoPrefixMessage("time-units." + key, key);
    }

    private void giveRewards(Player player, Zone zone) {
        for (Zone.Reward reward : zone.getRewards()) {
            if (Math.random() * 100 <= reward.getChance()) {
                if (reward.getMessages() != null && !reward.getMessages().isEmpty()) {
                    for (String msg : reward.getMessages()) {
                        if (msg != null && !msg.trim().isEmpty()) {
                            String formatted = ColorUtils.color(CommandPlaceholderUtils.replacePlayerPlaceholders(msg, player));
                            player.sendMessage(formatted);
                        }
                    }
                }
                for (String command : reward.getCommands()) {
                    Bukkit.dispatchCommand(Bukkit.getConsoleSender(), CommandPlaceholderUtils.replacePlayerPlaceholders(command, player));
                }
                playConfiguredSound(player, "sounds.reward", "ENTITY_PLAYER_LEVELUP");
            }
        }
    }

    private void giveVoids(Player player, Zone zone) {
        double multiplier = plugin.getMultiplierManager().getFinalVoidsMultiplier(player);
        double baseVoids = zone.rollVoidsPerInterval();
        double voids = baseVoids * multiplier;
        plugin.getDatabaseManager().addVoids(player.getUniqueId(), voids);

        String msg = plugin.getMessageManager().getMessage("voids-earned", "&aYou earned &f{amount} &aVoids!");
        msg = msg.replace("{amount}", FormatUtils.formatAmount(voids));
        player.sendMessage(ColorUtils.color(msg));
    }

    public void unloadPlayer(UUID uuid) {
        ipLimitNotified.remove(uuid);
        zonePermissionNotified.remove(uuid);
        Player player = plugin.getServer().getPlayer(uuid);
        if (player != null && currentZone.containsKey(uuid)) {
            onLeaveZone(player);
        }
    }

    public long getCurrentSessionAfkMillis(UUID uuid) {
        long tracked = trackedAfkMillis.getOrDefault(uuid, 0L);
        if (currentZone.containsKey(uuid)) {
            long now = System.currentTimeMillis();
            long last = lastTickTime.getOrDefault(uuid, now);
            tracked += Math.max(0L, now - last);
        }
        return tracked;
    }

    private void accumulateSessionTime(UUID uuid) {
        if (!currentZone.containsKey(uuid)) {
            return;
        }

        long currentTime = System.currentTimeMillis();
        long last = lastTickTime.getOrDefault(uuid, currentTime);
        trackedAfkMillis.merge(uuid, Math.max(0L, currentTime - last), Long::sum);
        lastTickTime.put(uuid, currentTime);
    }

    private void flushTrackedTime(UUID uuid) {
        long tracked = trackedAfkMillis.getOrDefault(uuid, 0L);
        if (tracked <= 0L) {
            return;
        }

        plugin.getDatabaseManager().addAfkTimeMillis(uuid, tracked);
        trackedAfkMillis.put(uuid, 0L);
    }

    private void flushAllTrackedTimes() {
        for (UUID uuid : new HashMap<>(trackedAfkMillis).keySet()) {
            accumulateSessionTime(uuid);
            flushTrackedTime(uuid);
        }
    }
}
