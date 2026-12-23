package com.x1miya.winter;

import java.util.concurrent.ThreadLocalRandom;

import org.bukkit.Keyed;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.World;
import org.bukkit.block.Biome;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Levelled;
import org.bukkit.block.data.type.Snow;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;

public final class WinterTask implements Runnable {

    public static final String GOLEM_TAG = "x1_winter_golem";

    private final WinterPlugin plugin;
    private final WinterConfig config;
    private final BiomeManager biomeManager;
    private int tickCounter = 0;

    public WinterTask(WinterPlugin plugin, WinterConfig config, BiomeManager biomeManager) {
        this.plugin = plugin;
        this.config = config;
        this.biomeManager = biomeManager;
    }

    @Override
    public void run() {
        tickCounter++;
        ThreadLocalRandom rng = ThreadLocalRandom.current();

        // Persist dirty biome backup every ~60s (120 * 10 ticks)
        if (tickCounter % 120 == 0) {
            if (config.isEnabled() && config.isEternalStorm()) {
                plugin.applyWeatherNow();
            }
            biomeManager.saveBackupIfDirty();
        }

        if (!config.isEnabled()) {
            if (config.isRestoreMode() && config.isSpringThaw()) {
                tickSpringThaw(rng);
            }
            return;
        }

        boolean doSnow = config.isAccumulateSnow();
        boolean doIce = config.isFreezeWater();
        boolean doGolems = config.isSpawnSnowmen() && (tickCounter % 24 == 0) && config.getMaxGolemsNearPlayer() > 0;
        int maxLight = config.getMaxBlockLight();
        int checks = config.getSnowChecksPerPlayer();
        int radius = config.getSnowRadius();

        for (Player p : plugin.getServer().getOnlinePlayers()) {
            World w = p.getWorld();
            if (!config.isWorldAllowed(w)) {
                continue;
            }
            int maxLayers = plugin.getEffectiveMaxSnowLayers(w);
            Location pl = p.getLocation();
            int px = pl.getBlockX();
            int pz = pl.getBlockZ();

            // 1. Snow layer accumulation & surface water freezing under open sky (only while snowing)
            boolean snowing = w.hasStorm();
            if (snowing && (doSnow || doIce)) {
                for (int i = 0; i < checks; i++) {
                    int x = px + rng.nextInt(-radius, radius + 1);
                    int z = pz + rng.nextInt(-radius, radius + 1);
                    if (!w.isChunkLoaded(x >> 4, z >> 4)) {
                        continue;
                    }
                    int topY = w.getHighestBlockYAt(x, z);
                    if (topY < w.getMinHeight() || topY >= w.getMaxHeight() - 2) {
                        continue;
                    }
                    Block top = w.getBlockAt(x, topY, z);
                    Material tm = top.getType();

                    if (doIce && tm == Material.WATER) {
                        if (top.getLightFromBlocks() < maxLight
                            && top.getBlockData() instanceof Levelled lvl
                            && lvl.getLevel() == 0) {
                            top.setType(Material.ICE, false);
                        }
                        continue;
                    }

                    if (!doSnow) {
                        continue;
                    }

                    Block above = w.getBlockAt(x, topY + 1, z);
                    Material am = above.getType();

                    if (am == Material.SNOW) {
                        if (rng.nextInt(5) == 0 && above.getLightFromBlocks() < maxLight) {
                            BlockData bd = above.getBlockData();
                            if (bd instanceof Snow snow && snow.getLayers() < maxLayers) {
                                snow.setLayers(snow.getLayers() + 1);
                                above.setBlockData(snow, false);
                            }
                        }
                        continue;
                    }

                    if (tm == Material.SNOW) {
                        if (rng.nextInt(5) == 0 && top.getLightFromBlocks() < maxLight) {
                            BlockData bd = top.getBlockData();
                            if (bd instanceof Snow snow && snow.getLayers() < maxLayers) {
                                snow.setLayers(snow.getLayers() + 1);
                                top.setBlockData(snow, false);
                            }
                        }
                        continue;
                    }

                    if (!isSnowableSurface(tm)) {
                        continue;
                    }
                    if ((am == Material.AIR || am == Material.CAVE_AIR)
                        && above.getLightFromBlocks() < maxLight) {
                        above.setType(Material.SNOW, false);
                    }
                }
            }

            // 2. Natural Snow Golem spawning (every ~12s, 25% chance, capped per player area)
            if (doGolems && rng.nextInt(4) == 0) {
                trySpawnSnowGolem(w, p, px, pz, rng);
            }
        }
    }

    private void trySpawnSnowGolem(World w, Player p, int px, int pz, ThreadLocalRandom rng) {
        int nearbyGolems = 0;
        for (Entity e : p.getNearbyEntities(36, 18, 36)) {
            if (e.getType() == EntityType.SNOW_GOLEM) {
                nearbyGolems++;
            }
        }
        if (nearbyGolems >= config.getMaxGolemsNearPlayer()) {
            return;
        }

        int sx = px + rng.nextInt(-22, 23);
        int sz = pz + rng.nextInt(-22, 23);
        int dx = sx - px;
        int dz = sz - pz;
        if (dx * dx + dz * dz < 64) {
            return;
        }
        if (!w.isChunkLoaded(sx >> 4, sz >> 4)) {
            return;
        }

        int sy = w.getHighestBlockYAt(sx, sz);
        if (sy < w.getMinHeight() + 2 || sy >= w.getMaxHeight() - 3) {
            return;
        }

        Block ground = w.getBlockAt(sx, sy, sz);
        Material gm = ground.getType();
        if (gm == Material.SNOW) {
            ground = w.getBlockAt(sx, sy - 1, sz);
            gm = ground.getType();
        }
        if (!isSnowableSurface(gm)) {
            return;
        }

        int spawnY = sy + 1;
        Block b1 = w.getBlockAt(sx, spawnY, sz);
        Block b2 = w.getBlockAt(sx, spawnY + 1, sz);
        if ((b1.getType() == Material.AIR || b1.getType() == Material.SNOW)
            && b2.getType() == Material.AIR) {
            Location sl = new Location(w, sx + 0.5, spawnY, sz + 0.5);
            Entity golem = w.spawnEntity(sl, EntityType.SNOW_GOLEM);
            if (golem != null) {
                golem.addScoreboardTag(GOLEM_TAG);
            }
        }
    }

    private void tickSpringThaw(ThreadLocalRandom rng) {
        int checks = config.getThawChecksPerPlayer();
        int radius = config.getSnowRadius();

        for (Player p : plugin.getServer().getOnlinePlayers()) {
            World w = p.getWorld();
            if (!config.isWorldAllowed(w)) {
                continue;
            }
            Location pl = p.getLocation();
            int px = pl.getBlockX();
            int pz = pl.getBlockZ();

            for (int i = 0; i < checks; i++) {
                int x = px + rng.nextInt(-radius, radius + 1);
                int z = pz + rng.nextInt(-radius, radius + 1);
                if (!w.isChunkLoaded(x >> 4, z >> 4)) {
                    continue;
                }
                int topY = w.getHighestBlockYAt(x, z);
                if (topY < w.getMinHeight() || topY >= w.getMaxHeight() - 2) {
                    continue;
                }
                Block top = w.getBlockAt(x, topY, z);
                Block above = w.getBlockAt(x, topY + 1, z);
                Material tm = top.getType();
                Material am = above.getType();

                if (am != Material.SNOW && tm != Material.SNOW && tm != Material.ICE) {
                    continue;
                }
                if (isNaturallyColdBiome(w.getBiome(x, topY, z))) {
                    continue;
                }
                if (am == Material.SNOW) {
                    above.setType(Material.AIR, false);
                } else if (tm == Material.SNOW) {
                    top.setType(Material.AIR, false);
                } else {
                    // Always convert ice back to water so oceans/rivers never drain
                    top.setType(Material.WATER, false);
                }
            }
        }
    }

    private static boolean isNaturallyColdBiome(Biome biome) {
        if (biome == null) {
            return false;
        }
        NamespacedKey nk = ((Keyed) biome).getKey();
        if (nk == null) {
            return false;
        }
        String k = nk.getKey();
        return k.startsWith("snowy_")
            || k.startsWith("frozen_")
            || k.equals("ice_spikes")
            || k.equals("grove")
            || k.equals("jagged_peaks");
    }

    public static boolean isSnowableSurface(Material m) {
        if (m == null) {
            return false;
        }
        if (m == Material.WATER || m == Material.LAVA || m == Material.SNOW || m == Material.POWDER_SNOW) {
            return false;
        }
        String name = m.name();
        if (name.endsWith("_LEAVES")) {
            return true;
        }
        if (name.contains("GLASS") || name.contains("BED") || name.contains("CHEST")
            || name.contains("BARREL") || name.contains("HOPPER") || name.contains("SHULKER")
            || name.contains("MAGMA") || name.contains("CAMPFIRE") || name.contains("CACTUS")
            || name.contains("FARMLAND") || name.contains("PATH") || name.contains("SLAB")
            || name.contains("STAIRS") || name.contains("ICE") || name.contains("SPAWNER")
            || name.contains("PORTAL") || name.contains("PISTON") || name.contains("BEACON")
            || name.contains("FURNACE") || name.contains("SMOKER") || name.contains("ANVIL")) {
            return false;
        }
        return m.isOccluding();
    }
}
