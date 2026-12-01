package com.mimistudio.mimiafk.utils;

import com.mimistudio.mimiafk.MimiAFK;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.lang.reflect.Method;
import java.util.function.Consumer;

public class SchedulerUtils {

    private static boolean isFolia = false;

    static {
        try {
            Class.forName("io.papermc.paper.threadedregions.RegionizedServer");
            isFolia = true;
        } catch (ClassNotFoundException e) {
            isFolia = false;
        }
    }

    public static boolean isFolia() {
        return isFolia;
    }

    public static void runAsync(MimiAFK plugin, Runnable runnable) {
        if (isFolia) {
            try {
                Object asyncScheduler = Bukkit.class.getMethod("getAsyncScheduler").invoke(null);
                Class<?> asyncSchedulerClass = Class.forName("io.papermc.paper.threadedregions.scheduler.AsyncScheduler");
                Method runNow = asyncSchedulerClass.getMethod("runNow", org.bukkit.plugin.Plugin.class, Consumer.class);
                runNow.invoke(asyncScheduler, plugin, (Consumer<Object>) task -> runnable.run());
            } catch (Exception e) {
                Bukkit.getScheduler().runTaskAsynchronously(plugin, runnable);
            }
        } else {
            Bukkit.getScheduler().runTaskAsynchronously(plugin, runnable);
        }
    }

    public static void runAsyncTimer(MimiAFK plugin, Runnable runnable, long delayTicks, long periodTicks) {
        if (isFolia) {
            try {
                Object asyncScheduler = Bukkit.class.getMethod("getAsyncScheduler").invoke(null);
                Class<?> asyncSchedulerClass = Class.forName("io.papermc.paper.threadedregions.scheduler.AsyncScheduler");
                Method runAtFixedRate = asyncSchedulerClass.getMethod("runAtFixedRate", org.bukkit.plugin.Plugin.class, Consumer.class, long.class, long.class, java.util.concurrent.TimeUnit.class);
                runAtFixedRate.invoke(asyncScheduler, plugin, (Consumer<Object>) task -> runnable.run(), delayTicks * 50L, periodTicks * 50L, java.util.concurrent.TimeUnit.MILLISECONDS);
            } catch (Exception e) {
                Bukkit.getScheduler().runTaskTimerAsynchronously(plugin, runnable, delayTicks, periodTicks);
            }
        } else {
            Bukkit.getScheduler().runTaskTimerAsynchronously(plugin, runnable, delayTicks, periodTicks);
        }
    }

    public static void runOnPlayerRegion(MimiAFK plugin, Player player, Runnable runnable) {
        if (isFolia) {
            try {
                Method getScheduler = player.getClass().getMethod("getScheduler");
                Object entityScheduler = getScheduler.invoke(player);
                Class<?> entitySchedulerClass = Class.forName("io.papermc.paper.threadedregions.scheduler.EntityScheduler");
                Method run = entitySchedulerClass.getMethod("run", org.bukkit.plugin.Plugin.class, Consumer.class, Runnable.class);
                run.invoke(entityScheduler, plugin, (Consumer<Object>) task -> runnable.run(), null);
            } catch (Exception e) {
                Bukkit.getScheduler().runTask(plugin, runnable);
            }
        } else {
            if (Bukkit.isPrimaryThread()) {
                runnable.run();
            } else {
                Bukkit.getScheduler().runTask(plugin, runnable);
            }
        }
    }
}
