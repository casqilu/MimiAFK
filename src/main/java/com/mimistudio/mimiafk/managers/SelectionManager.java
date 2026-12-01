package com.mimistudio.mimiafk.managers;

import com.mimistudio.mimiafk.MimiAFK;
import com.mimistudio.mimiafk.shapes.ShapeParticleRenderer;
import com.mimistudio.mimiafk.shapes.ShapeType;
import com.mimistudio.mimiafk.utils.SchedulerUtils;
import org.bukkit.Location;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class SelectionManager {

    private final MimiAFK plugin;

    private final Map<UUID, ShapeType> playerShapes = new HashMap<>();

    private final Map<UUID, Location[]> playerSelections = new HashMap<>();

    private volatile boolean running = true;

    public SelectionManager(MimiAFK plugin) {
        this.plugin = plugin;
        startPreviewTask();
    }

    public ShapeType getShape(UUID uuid) {
        return playerShapes.getOrDefault(uuid, ShapeType.CUBOID);
    }

    public void setShape(UUID uuid, ShapeType shape) {
        playerShapes.put(uuid, shape);
    }

    public Location[] getSelections(UUID uuid) {
        return playerSelections.computeIfAbsent(uuid, k -> new Location[2]);
    }

    public void setPos1(UUID uuid, Location loc) {
        getSelections(uuid)[0] = loc;
    }

    public void setPos2(UUID uuid, Location loc) {
        getSelections(uuid)[1] = loc;
    }

    public boolean hasSelection(UUID uuid) {
        Location[] locs = playerSelections.get(uuid);
        return locs != null && locs[0] != null && locs[1] != null;
    }

    public void clearSelection(UUID uuid) {
        playerSelections.remove(uuid);
    }

    private void startPreviewTask() {
        SchedulerUtils.runAsyncTimer(plugin, () -> {
            if (!running) return;
            for (Player player : plugin.getServer().getOnlinePlayers()) {
                if (!player.hasPermission("mimiafk.admin")) continue;
                UUID uuid = player.getUniqueId();
                if (!hasSelection(uuid)) continue;
                Location[] locs = playerSelections.get(uuid);
                ShapeParticleRenderer.render(player, getShape(uuid), locs[0], locs[1]);
            }
        }, 10L, 8L);
    }

    public void cleanup() {
        running = false;
        playerShapes.clear();
        playerSelections.clear();
    }
}
