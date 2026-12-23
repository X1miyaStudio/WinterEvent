package com.x1miya.winter;

import java.lang.reflect.Field;
import java.lang.reflect.Method;

import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

public final class WinterPlugin extends JavaPlugin {

    private WinterConfig winterConfig;
    private BiomeManager biomeManager;
    private SantaManager santaManager;
    private WinterTask winterTask;
    private BukkitTask loopTask;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        winterConfig = new WinterConfig();
        reloadPluginConfig();

        biomeManager = new BiomeManager(this, winterConfig);
        biomeManager.loadBackup();
        santaManager = new SantaManager(this, winterConfig);
        winterTask = new WinterTask(this, winterConfig, biomeManager, santaManager);

        getServer().getPluginManager().registerEvents(new WinterListener(winterConfig, biomeManager, santaManager), this);

        PluginCommand cmd = getCommand("winter");
        if (cmd != null) {
            WinterCommand executor = new WinterCommand(this, winterConfig, biomeManager, santaManager, winterTask);
            cmd.setExecutor(executor);
            cmd.setTabCompleter(executor);
        }

        PluginCommand wishCmd = getCommand("wish");
        if (wishCmd != null) {
            wishCmd.setExecutor(new WishCommand(winterConfig, santaManager));
        }

        loopTask = getServer().getScheduler().runTaskTimer(
            this,
            winterTask,
            20L,
            10L
        );

        if (winterConfig.isEnabled()) {
            applyWeatherNow();
            syncSnowHeightToWorlds(winterConfig.getMaxSnowLayers());
            if (winterConfig.isConvertBiomes()) {
                biomeManager.convertLoadedWorlds();
            }
        } else if (winterConfig.isRestoreMode()) {
            biomeManager.restoreLoadedWorlds();
        }

        getLogger().info("WinterEvent v1.0.0 enabled (active=" + winterConfig.isEnabled()
            + ", biome=" + winterConfig.getWinterBiomeKey()
            + ", backedUpChunks=" + biomeManager.getBackedUpChunkCount() + ").");
    }

    @Override
    public void onDisable() {
        if (loopTask != null) {
            loopTask.cancel();
            loopTask = null;
        }
        if (santaManager != null) {
            santaManager.cleanupAllActive();
        }
        if (biomeManager != null) {
            biomeManager.saveBackupIfDirty();
        }
    }

    public void reloadPluginConfig() {
        reloadConfig();
        winterConfig.load(getConfig());
    }

    public void applyWeatherNow() {
        if (!winterConfig.isEnabled() || !winterConfig.isEternalStorm()) {
            return;
        }
        for (World w : getServer().getWorlds()) {
            if (winterConfig.isWorldAllowed(w)) {
                w.setStorm(true);
                w.setWeatherDuration(24000 * 5);
            }
        }
    }

    public void clearWeatherNow() {
        for (World w : getServer().getWorlds()) {
            if (winterConfig.isWorldAllowed(w)) {
                w.setStorm(false);
            }
        }
    }

    public int getEffectiveMaxSnowLayers(World world) {
        Integer grVal = getSnowAccumulationHeight(world);
        if (grVal != null && grVal >= 1 && grVal <= 8) {
            if (grVal != winterConfig.getMaxSnowLayers()) {
                winterConfig.setMaxSnowLayers(grVal);
                getConfig().set("max-snow-layers", grVal);
                saveConfig();
            }
            return grVal;
        }
        return winterConfig.getMaxSnowLayers();
    }

    public void syncSnowHeightToWorlds(int layers) {
        int clamped = Math.max(1, Math.min(8, layers));
        for (World w : getServer().getWorlds()) {
            if (winterConfig.isWorldAllowed(w)) {
                setSnowAccumulationHeight(w, clamped);
            }
        }
    }

    private static Object resolveSnowAccumulationRule() {
        try {
            Class<?> grClass = Class.forName("org.bukkit.GameRule");
            try {
                Field f = grClass.getField("SNOW_ACCUMULATION_HEIGHT");
                Object val = f.get(null);
                if (val != null) {
                    return val;
                }
            } catch (NoSuchFieldException ignored) {
            }
            Method getByName = grClass.getMethod("getByName", String.class);
            Object byName = getByName.invoke(null, "snow_accumulation_height");
            if (byName != null) {
                return byName;
            }
        } catch (Throwable ignored) {
        }
        try {
            Class<?> regClass = Class.forName("org.bukkit.Registry");
            Field f = regClass.getField("GAME_RULE");
            Object reg = f.get(null);
            if (reg != null) {
                Method get = reg.getClass().getMethod("get", NamespacedKey.class);
                Object rule = get.invoke(reg, NamespacedKey.minecraft("snow_accumulation_height"));
                if (rule != null) {
                    return rule;
                }
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    private static Integer getSnowAccumulationHeight(World world) {
        try {
            Object rule = resolveSnowAccumulationRule();
            if (rule == null) {
                return null;
            }
            Class<?> grClass = Class.forName("org.bukkit.GameRule");
            Method m = world.getClass().getMethod("getGameRuleValue", grClass);
            Object val = m.invoke(world, rule);
            if (val instanceof Integer i) {
                return i;
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    private static void setSnowAccumulationHeight(World world, int value) {
        try {
            Object rule = resolveSnowAccumulationRule();
            if (rule == null) {
                return;
            }
            Class<?> grClass = Class.forName("org.bukkit.GameRule");
            Method m = world.getClass().getMethod("setGameRule", grClass, Object.class);
            m.invoke(world, rule, Integer.valueOf(value));
        } catch (Throwable ignored) {
        }
    }
}
