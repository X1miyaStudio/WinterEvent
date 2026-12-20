package com.x1miya.winter;

import org.bukkit.World;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

public final class WinterPlugin extends JavaPlugin {

    private WinterConfig winterConfig;
    private BiomeManager biomeManager;
    private BukkitTask loopTask;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        winterConfig = new WinterConfig();
        reloadPluginConfig();

        biomeManager = new BiomeManager(this, winterConfig);
        biomeManager.loadBackup();

        getServer().getPluginManager().registerEvents(new WinterListener(winterConfig, biomeManager), this);

        PluginCommand cmd = getCommand("winter");
        if (cmd != null) {
            WinterCommand executor = new WinterCommand(this, winterConfig, biomeManager);
            cmd.setExecutor(executor);
            cmd.setTabCompleter(executor);
        }

        loopTask = getServer().getScheduler().runTaskTimer(
            this,
            new WinterTask(this, winterConfig, biomeManager),
            20L,
            10L
        );

        if (winterConfig.isEnabled()) {
            applyWeatherNow();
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
}
