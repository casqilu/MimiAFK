package com.mimistudio.mimiafk.data;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class PlayerData {

    private final UUID uuid;
    private double voids;
    private long lastAfkTime;
    private String currentZone;
    private long timeInZone;
    private List<String> purchasedUpgrades;

    public PlayerData(UUID uuid, double voids, List<String> purchasedUpgrades) {
        this.uuid = uuid;
        this.voids = voids;
        this.lastAfkTime = System.currentTimeMillis();
        this.currentZone = null;
        this.timeInZone = 0;
        this.purchasedUpgrades = purchasedUpgrades != null ? purchasedUpgrades : new ArrayList<>();
    }

    public UUID getUuid() {
        return uuid;
    }

    public double getVoids() {
        return voids;
    }

    public void setVoids(double voids) {
        this.voids = voids;
    }

    public void addVoids(double amount) {
        this.voids += amount;
    }

    public void removeVoids(double amount) {
        this.voids = Math.max(0, this.voids - amount);
    }

    public long getLastAfkTime() {
        return lastAfkTime;
    }

    public void setLastAfkTime(long lastAfkTime) {
        this.lastAfkTime = lastAfkTime;
    }

    public String getCurrentZone() {
        return currentZone;
    }

    public void setCurrentZone(String currentZone) {
        this.currentZone = currentZone;
    }

    public long getTimeInZone() {
        return timeInZone;
    }

    public void setTimeInZone(long timeInZone) {
        this.timeInZone = timeInZone;
    }

    public void addTimeInZone(long time) {
        this.timeInZone += time;
    }

    public List<String> getPurchasedUpgrades() {
        return purchasedUpgrades;
    }

    public void addPurchasedUpgrade(String upgradeId) {
        if (!purchasedUpgrades.contains(upgradeId)) {
            purchasedUpgrades.add(upgradeId);
        }
    }

    public boolean hasPurchasedUpgrade(String upgradeId) {
        return purchasedUpgrades.contains(upgradeId);
    }
}
