package com.x1miya.winter;

import java.util.concurrent.ThreadLocalRandom;

import org.bukkit.GameMode;
import org.bukkit.HeightMap;
import org.bukkit.Keyed;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Biome;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Levelled;
import org.bukkit.block.data.Snowable;
import org.bukkit.block.data.type.Snow;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.PlayerInventory;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;

public final class WinterTask implements Runnable {

    public static final String GOLEM_TAG = "x1_winter_golem";

    private final WinterPlugin plugin;
    private final WinterConfig config;
    private final BiomeManager biomeManager;
    private final SantaManager santaManager;
    private int tickCounter = 0;
    private int weatherCycleTicks = 0;
    private boolean cycleStorming = false;
    private boolean cycleInitialized = false;
    private boolean blizzardActive = false;
    private int blizzardRemainingTicks = 0;

    public boolean isBlizzardActive() {
        return blizzardActive;
    }

    public void startBlizzard(int durationMinutes) {
        int mins = Math.max(1, Math.min(60, durationMinutes));
        blizzardActive = true;
        blizzardRemainingTicks = mins * 60 * 20;
        cycleStorming = true;
        weatherCycleTicks = 0;
        for (World w : plugin.getServer().getWorlds()) {
            if (config.isWorldAllowed(w)) {
                w.setStorm(true);
                w.setWeatherDuration(blizzardRemainingTicks + 400);
                String msg = WinterMessages.blizzardStart(config);
                for (Player p : w.getPlayers()) {
                    p.sendMessage(msg);
                }
            }
        }
    }

    public void stopBlizzard(boolean announce) {
        if (!blizzardActive) {
            return;
        }
        blizzardActive = false;
        blizzardRemainingTicks = 0;
        if (announce) {
            String msg = WinterMessages.blizzardEnd(config);
            for (World w : plugin.getServer().getWorlds()) {
                if (config.isWorldAllowed(w)) {
                    for (Player p : w.getPlayers()) {
                        p.sendMessage(msg);
                    }
                }
            }
        }
    }

    public WinterTask(WinterPlugin plugin, WinterConfig config, BiomeManager biomeManager, SantaManager santaManager) {
        this.plugin = plugin;
        this.config = config;
        this.biomeManager = biomeManager;
        this.santaManager = santaManager;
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

        // Process queued Santa sleigh deliveries every ~2s (4 * 10 ticks)
        if (tickCounter % 4 == 0 && santaManager != null) {
            santaManager.tickDeliveryQueue();
        }

        if (!config.isEnabled()) {
            if (blizzardActive) {
                stopBlizzard(false);
            }
            if (config.isRestoreMode() && config.isSpringThaw()) {
                tickSpringThaw(rng);
            }
            return;
        }

        // Tick active Blizzard timer
        if (blizzardActive) {
            blizzardRemainingTicks -= 10;
            if (blizzardRemainingTicks <= 0) {
                stopBlizzard(true);
            }
        }

        // Automatic periodic storm/clear cycle when eternal-storm is disabled
        if (!blizzardActive && !config.isEternalStorm() && config.isWeatherCycle()) {
            tickWeatherCycle(rng);
        }

        boolean doSnow = config.isAccumulateSnow();
        boolean doIce = config.isFreezeWater();
        boolean doGolems = config.isSpawnSnowmen() && (tickCounter % 24 == 0) && config.getMaxGolemsNearPlayer() > 0;
        boolean doFreeze = config.isFreezeMechanic() && (tickCounter % 2 == 0);
        boolean doBreath = config.isBreathVapor() && (tickCounter % 5 == 0);
        boolean doWind = config.isBlizzardWind();
        boolean inBlizzard = blizzardActive;
        int maxLight = config.getMaxBlockLight();
        int baseChecks = config.getSnowChecksPerPlayer();
        int checks = inBlizzard ? Math.min(64, baseChecks * config.getBlizzardSnowMultiplier()) : baseChecks;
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
                    int topY = w.getHighestBlockYAt(x, z, HeightMap.WORLD_SURFACE);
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
                            stackSnowUp(w, x, topY + 1, z, above, maxLayers, config.getMaxSnowBlocks());
                        }
                        continue;
                    }

                    if (tm == Material.SNOW) {
                        if (rng.nextInt(5) == 0 && top.getLightFromBlocks() < maxLight) {
                            stackSnowUp(w, x, topY, z, top, maxLayers, config.getMaxSnowBlocks());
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

            // 3. Frost vignette / warming, breath vapor, blizzard wind gusts & storm effects
            boolean openSky = isOutdoors(w, px, pl.getBlockY(), pz);
            if (doFreeze) {
                tickPlayerFreeze(w, p, openSky, snowing, inBlizzard);
            }
            if (doBreath && openSky && rng.nextInt(10) < 6) {
                spawnBreathVapor(p);
            }
            if (snowing && openSky && (doWind || inBlizzard)) {
                spawnWindGust(p, pl, rng, inBlizzard);
            }
            if (inBlizzard && snowing && openSky) {
                tickBlizzardEffects(w, p, pl);
            }
        }
    }

    private void tickWeatherCycle(ThreadLocalRandom rng) {
        if (!cycleInitialized) {
            cycleInitialized = true;
            for (World w : plugin.getServer().getWorlds()) {
                if (config.isWorldAllowed(w)) {
                    cycleStorming = w.hasStorm();
                    break;
                }
            }
            weatherCycleTicks = 0;
            return;
        }
        weatherCycleTicks += 10;
        int targetTicks = (cycleStorming ? config.getStormMinutes() : config.getClearMinutes()) * 60 * 20;
        if (weatherCycleTicks >= targetTicks) {
            weatherCycleTicks = 0;
            cycleStorming = !cycleStorming;
            if (cycleStorming && config.isBlizzardEnabled() && rng.nextDouble() < config.getBlizzardChance()) {
                startBlizzard(config.getBlizzardDurationMinutes());
                return;
            }
            int nextDuration = (cycleStorming ? config.getStormMinutes() : config.getClearMinutes()) * 60 * 20 + 200;
            for (World w : plugin.getServer().getWorlds()) {
                if (config.isWorldAllowed(w)) {
                    w.setStorm(cycleStorming);
                    w.setWeatherDuration(nextDuration);
                }
            }
        }
    }

    private boolean isOutdoors(World w, int x, int y, int z) {
        if (!w.isChunkLoaded(x >> 4, z >> 4)) {
            return false;
        }
        int topY = w.getHighestBlockYAt(x, z);
        return y >= topY - 1;
    }

    private void tickPlayerFreeze(World w, Player p, boolean openSky, boolean snowing, boolean inBlizzard) {
        GameMode gm = p.getGameMode();
        if (gm == GameMode.CREATIVE || gm == GameMode.SPECTATOR) {
            if (p.getFreezeTicks() > 0) {
                p.setFreezeTicks(0);
            }
            return;
        }
        Location loc = p.getLocation();
        Block feet = w.getBlockAt(loc.getBlockX(), loc.getBlockY(), loc.getBlockZ());
        int light = feet.getLightFromBlocks();
        int leatherPieces = countLeatherArmor(p.getInventory());
        boolean warm = !openSky || !snowing || light >= config.getFreezeHeatLight() || leatherPieces >= 4;

        int current = p.getFreezeTicks();
        if (warm) {
            if (current > 0) {
                p.setFreezeTicks(Math.max(0, current - 8));
            }
            return;
        }
        boolean allowDamage = config.isFreezeDamage() || (inBlizzard && config.isBlizzardFreezeDamage());
        int cap = allowDamage ? 160 : 130;
        int baseGain = Math.max(1, 5 - leatherPieces);
        int gain = inBlizzard ? baseGain * 2 : baseGain;
        if (current < cap) {
            p.setFreezeTicks(Math.min(cap, current + gain));
        }
    }

    private void tickBlizzardEffects(World w, Player p, Location pl) {
        GameMode gm = p.getGameMode();
        if (gm == GameMode.CREATIVE || gm == GameMode.SPECTATOR) {
            return;
        }
        int leatherPieces = countLeatherArmor(p.getInventory());
        // Howling wind audio every ~2.5s outdoors
        if (config.isBlizzardWindSound() && tickCounter % 5 == 0) {
            p.playSound(pl, Sound.ITEM_ELYTRA_FLYING, 0.25f, 0.55f);
        }
        // Mild slowness in gale unless wearing full leather armor
        if (config.isBlizzardSlowness() && leatherPieces < 4 && tickCounter % 4 == 0) {
            p.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 50, 0, true, false, false));
        }
        // Dynamic variable-strength wind gusts every ~1s unless wearing full leather armor or crouching
        if (config.isBlizzardWindPush() && leatherPieces < 4 && !p.isSneaking() && tickCounter % 2 == 0) {
            ThreadLocalRandom rng = ThreadLocalRandom.current();
            double angle = tickCounter * 0.015 + rng.nextDouble(-0.28, 0.28);
            boolean strongGust = rng.nextInt(4) == 0;
            double strength = strongGust
                ? rng.nextDouble(0.28, 0.44)
                : rng.nextDouble(0.11, 0.24);
            // Each leather armor piece slightly dampens wind push
            double armorScale = 1.0 - (leatherPieces * 0.16);
            strength *= armorScale;

            Vector vel = p.getVelocity();
            vel.setX(vel.getX() + Math.cos(angle) * strength);
            vel.setZ(vel.getZ() + Math.sin(angle) * strength);
            if (strongGust) {
                vel.setY(Math.max(vel.getY(), 0.06));
                if (config.isBlizzardWindSound()) {
                    p.playSound(pl, Sound.ITEM_ELYTRA_FLYING, 0.45f, 0.45f + (float) rng.nextDouble(0.0, 0.2));
                }
            }
            p.setVelocity(vel);
        }
    }

    private static int countLeatherArmor(PlayerInventory inv) {
        if (inv == null) {
            return 0;
        }
        int count = 0;
        ItemStack[] armor = inv.getArmorContents();
        if (armor == null) {
            return 0;
        }
        for (ItemStack item : armor) {
            if (item != null && item.getType().name().startsWith("LEATHER_")) {
                count++;
            }
        }
        return count;
    }

    private void spawnBreathVapor(Player p) {
        World w = p.getWorld();
        Location eye = p.getEyeLocation();
        double yawRad = Math.toRadians(eye.getYaw());
        double fx = -Math.sin(yawRad);
        double fz = Math.cos(yawRad);

        // Soft 3-puff staggered exhale using tiny directional WHITE_SMOKE (count=0 uses ox/oy/oz as velocity)
        for (int step = 0; step < 3; step++) {
            final long delay = step * 2L;
            plugin.getServer().getScheduler().runTaskLater(plugin, () -> {
                if (!p.isOnline()) {
                    return;
                }
                ThreadLocalRandom r = ThreadLocalRandom.current();
                Location cur = p.getEyeLocation();
                double cyaw = Math.toRadians(cur.getYaw());
                double cfx = -Math.sin(cyaw);
                double cfz = Math.cos(cyaw);

                double x = cur.getX() + cfx * 0.34 + r.nextDouble(-0.04, 0.04);
                double y = cur.getY() - 0.16 + r.nextDouble(-0.02, 0.02);
                double z = cur.getZ() + cfz * 0.34 + r.nextDouble(-0.04, 0.04);

                double vx = cfx * 0.045 + r.nextDouble(-0.008, 0.008);
                double vy = 0.014 + r.nextDouble(0.0, 0.008);
                double vz = cfz * 0.045 + r.nextDouble(-0.008, 0.008);

                w.spawnParticle(Particle.WHITE_SMOKE, x, y, z, 0, vx, vy, vz, 1.0);
            }, delay);
        }
    }

    private void spawnWindGust(Player p, Location pl, ThreadLocalRandom rng, boolean inBlizzard) {
        double angle = (tickCounter * 0.015);
        double speed = inBlizzard ? 0.32 : 0.12;
        double windX = Math.cos(angle) * speed;
        double windZ = Math.sin(angle) * speed;
        int flakes = inBlizzard ? 14 : 4;
        for (int i = 0; i < flakes; i++) {
            double x = pl.getX() + rng.nextDouble(-8.0, 8.0);
            double y = pl.getY() + rng.nextDouble(0.4, 4.8);
            double z = pl.getZ() + rng.nextDouble(-8.0, 8.0);
            p.spawnParticle(Particle.SNOWFLAKE, x, y, z, 0, windX, inBlizzard ? -0.08 : -0.05, windZ, 1.0);
        }
        if (inBlizzard) {
            // Sweeping white-out snow mist curtain
            for (int i = 0; i < 6; i++) {
                double x = pl.getX() + rng.nextDouble(-6.5, 6.5);
                double y = pl.getY() + rng.nextDouble(0.5, 3.8);
                double z = pl.getZ() + rng.nextDouble(-6.5, 6.5);
                p.spawnParticle(Particle.WHITE_SMOKE, x, y, z, 0, windX * 0.9, -0.02, windZ * 0.9, 1.0);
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
                int topY = w.getHighestBlockYAt(x, z, HeightMap.WORLD_SURFACE);
                if (topY < w.getMinHeight() || topY >= w.getMaxHeight() - 2) {
                    continue;
                }
                Block top = w.getBlockAt(x, topY, z);
                Block above = w.getBlockAt(x, topY + 1, z);
                Material tm = top.getType();
                Material am = above.getType();

                // Always melt from the absolute top snow layer downward (prevents floating snow!)
                if (am != Material.SNOW && tm != Material.SNOW && tm != Material.ICE) {
                    // If canopy covers ground snow, peek below leaves
                    if (tm.name().endsWith("_LEAVES")) {
                        int minScan = Math.max(w.getMinHeight(), topY - 16);
                        for (int sy = topY - 1; sy >= minScan; sy--) {
                            Block sub = w.getBlockAt(x, sy, z);
                            Material sm = sub.getType();
                            if (sm == Material.SNOW) {
                                if (!isNaturallyColdBiome(w.getBiome(x, sy, z))) {
                                    sub.setType(Material.AIR, false);
                                    if (sy - 1 >= w.getMinHeight()) {
                                        clearSnowyFlag(w.getBlockAt(x, sy - 1, z));
                                    }
                                }
                                break;
                            } else if (sm.isOccluding() && !sm.name().endsWith("_LEAVES")) {
                                break;
                            }
                        }
                    }
                    continue;
                }
                if (isNaturallyColdBiome(w.getBiome(x, topY, z))) {
                    continue;
                }
                if (am == Material.SNOW) {
                    above.setType(Material.AIR, false);
                    clearSnowyFlag(top);
                } else if (tm == Material.SNOW) {
                    top.setType(Material.AIR, false);
                    if (topY - 1 >= w.getMinHeight()) {
                        clearSnowyFlag(w.getBlockAt(x, topY - 1, z));
                    }
                } else {
                    // Always convert ice back to water so oceans/rivers never drain
                    top.setType(Material.WATER, false);
                }
            }
        }
    }

    private static void stackSnowUp(World w, int x, int y, int z, Block snowBlock, int maxLayersPerBlock, int maxBlocks) {
        BlockData bd = snowBlock.getBlockData();
        if (!(bd instanceof Snow snow)) {
            return;
        }
        int curLayers = snow.getLayers();
        if (curLayers < maxLayersPerBlock) {
            snow.setLayers(curLayers + 1);
            snowBlock.setBlockData(snow, false);
            return;
        }
        // When current block is full (8 layers), pile a new snow layer on top up to maxBlocks total height
        if (curLayers < 8 || maxBlocks <= 1 || y >= w.getMaxHeight() - 2) {
            return;
        }
        int depth = 1;
        int minY = w.getMinHeight();
        for (int cy = y - 1; cy >= minY && depth < maxBlocks; cy--) {
            if (w.getBlockAt(x, cy, z).getType() == Material.SNOW) {
                depth++;
            } else {
                break;
            }
        }
        if (depth >= maxBlocks) {
            return;
        }
        Block next = w.getBlockAt(x, y + 1, z);
        Material nm = next.getType();
        if (nm == Material.AIR || nm == Material.CAVE_AIR) {
            next.setType(Material.SNOW, false);
        }
    }

    public static void clearSnowyFlag(Block below) {
        if (below == null) {
            return;
        }
        BlockData bd = below.getBlockData();
        if (bd instanceof Snowable snowable && snowable.isSnowy()) {
            snowable.setSnowy(false);
            below.setBlockData(snowable, false);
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
