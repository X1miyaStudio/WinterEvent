package com.x1miya.winter;

import java.io.BufferedReader;
import java.io.BufferedWriter;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicBoolean;

import org.bukkit.Chunk;
import org.bukkit.Keyed;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.World;
import org.bukkit.block.Biome;

public final class BiomeManager {

    private static final int SURFACE_MIN_Y = 48;
    private static final int SURFACE_MAX_Y = 256;

    private final WinterPlugin plugin;
    private final WinterConfig config;
    private final File backupFile;
    private final Map<String, String> originalBiomes = new ConcurrentHashMap<>();
    private final AtomicBoolean dirty = new AtomicBoolean(false);

    public BiomeManager(WinterPlugin plugin, WinterConfig config) {
        this.plugin = plugin;
        this.config = config;
        this.backupFile = new File(plugin.getDataFolder(), "biomes_backup.txt");
    }

    public int getBackedUpChunkCount() {
        return originalBiomes.size();
    }

    public Biome resolveBiome(String key) {
        if (key != null && !key.isBlank()) {
            try {
                Biome b = Registry.BIOME.get(NamespacedKey.minecraft(key));
                if (b != null) {
                    return b;
                }
            } catch (Throwable ignored) {
            }
        }
        return Biome.SNOWY_TAIGA;
    }

    public void loadBackup() {
        if (!backupFile.exists()) {
            return;
        }
        try (BufferedReader br = new BufferedReader(
            new InputStreamReader(new FileInputStream(backupFile), StandardCharsets.UTF_8))) {
            String line;
            while ((line = br.readLine()) != null) {
                String trimmed = line.trim();
                if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                    continue;
                }
                String[] parts = trimmed.split(",", 4);
                if (parts.length == 4) {
                    originalBiomes.put(parts[0] + "," + parts[1] + "," + parts[2], parts[3]);
                }
            }
        } catch (Exception e) {
            plugin.getLogger().warning("Could not load biome backup: " + e.getMessage());
        }
    }

    public synchronized void saveBackupIfDirty() {
        if (!dirty.get()) {
            return;
        }
        saveBackup();
    }

    public synchronized void saveBackup() {
        try {
            File folder = plugin.getDataFolder();
            if (!folder.exists()) {
                folder.mkdirs();
            }
            File tmp = new File(folder, "biomes_backup.txt.tmp");
            try (BufferedWriter bw = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(tmp), StandardCharsets.UTF_8))) {
                for (Map.Entry<String, String> entry : originalBiomes.entrySet()) {
                    bw.write(entry.getKey());
                    bw.write(',');
                    bw.write(entry.getValue());
                    bw.newLine();
                }
            }
            try {
                Files.move(tmp.toPath(), backupFile.toPath(),
                    StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (Exception atomicFailed) {
                Files.move(tmp.toPath(), backupFile.toPath(), StandardCopyOption.REPLACE_EXISTING);
            }
            dirty.set(false);
        } catch (Exception e) {
            plugin.getLogger().warning("Could not save biome backup: " + e.getMessage());
        }
    }

    public void convertChunkToWinter(Chunk chunk) {
        World w = chunk.getWorld();
        if (!config.isWorldAllowed(w)) {
            return;
        }
        int cx = chunk.getX();
        int cz = chunk.getZ();
        String key = w.getName() + "," + cx + "," + cz;

        int bx0 = cx << 4;
        int bz0 = cz << 4;
        String winterKey = config.getWinterBiomeKey();

        if (!originalBiomes.containsKey(key)) {
            String encoded = captureChunkSurfaceBiomes(w, bx0, bz0, winterKey);
            if (encoded != null) {
                originalBiomes.put(key, encoded);
                dirty.set(true);
            }
        }

        Biome target = resolveBiome(winterKey);
        int minY = Math.max(SURFACE_MIN_Y, w.getMinHeight());
        int maxY = Math.min(SURFACE_MAX_Y, w.getMaxHeight() - 1);

        for (int dx = 0; dx < 16; dx += 4) {
            for (int dz = 0; dz < 16; dz += 4) {
                for (int y = minY; y <= maxY; y += 4) {
                    w.setBiome(bx0 + dx, y, bz0 + dz, target);
                }
            }
        }
    }

    public boolean restoreChunkFromBackup(Chunk chunk) {
        World w = chunk.getWorld();
        if (!config.isWorldAllowed(w)) {
            return false;
        }
        String key = w.getName() + "," + chunk.getX() + "," + chunk.getZ();
        String encoded = originalBiomes.remove(key);
        if (encoded == null) {
            return false;
        }
        dirty.set(true);

        String[] cols = encoded.split(";");
        int bx0 = chunk.getX() << 4;
        int bz0 = chunk.getZ() << 4;
        int minY = Math.max(SURFACE_MIN_Y, w.getMinHeight());
        int maxY = Math.min(SURFACE_MAX_Y, w.getMaxHeight() - 1);

        if (cols.length == 16) {
            int idx = 0;
            for (int dx = 0; dx < 16; dx += 4) {
                for (int dz = 0; dz < 16; dz += 4) {
                    Biome orig = resolveBiome(cols[idx++]);
                    for (int y = minY; y <= maxY; y += 4) {
                        w.setBiome(bx0 + dx, y, bz0 + dz, orig);
                    }
                }
            }
        } else {
            Biome orig = resolveBiome(cols[0]);
            for (int dx = 0; dx < 16; dx += 4) {
                for (int dz = 0; dz < 16; dz += 4) {
                    for (int y = minY; y <= maxY; y += 4) {
                        w.setBiome(bx0 + dx, y, bz0 + dz, orig);
                    }
                }
            }
        }
        return true;
    }

    public int convertLoadedWorlds() {
        int count = 0;
        for (World w : plugin.getServer().getWorlds()) {
            if (config.isWorldAllowed(w)) {
                for (Chunk ch : w.getLoadedChunks()) {
                    convertChunkToWinter(ch);
                    count++;
                }
            }
        }
        saveBackupIfDirty();
        return count;
    }

    public int restoreLoadedWorlds() {
        int count = 0;
        for (World w : plugin.getServer().getWorlds()) {
            if (config.isWorldAllowed(w)) {
                w.setStorm(false);
                for (Chunk ch : w.getLoadedChunks()) {
                    if (restoreChunkFromBackup(ch)) {
                        count++;
                    }
                }
            }
        }
        saveBackupIfDirty();
        return count;
    }

    private String captureChunkSurfaceBiomes(World w, int bx0, int bz0, String winterKey) {
        String[] samples = new String[16];
        boolean allSame = true;
        boolean allWinter = true;
        int idx = 0;

        int minY = Math.max(SURFACE_MIN_Y, w.getMinHeight());
        int maxY = Math.min(SURFACE_MAX_Y, w.getMaxHeight() - 1);

        for (int dx = 0; dx < 16; dx += 4) {
            for (int dz = 0; dz < 16; dz += 4) {
                int sampleY = Math.max(minY, Math.min(maxY, w.getHighestBlockYAt(bx0 + dx, bz0 + dz)));
                Biome b = w.getBiome(bx0 + dx, sampleY, bz0 + dz);
                NamespacedKey nk = (b != null) ? ((Keyed) b).getKey() : null;
                String k = (nk != null) ? nk.getKey() : "plains";
                samples[idx] = k;
                if (idx > 0 && !k.equals(samples[0])) {
                    allSame = false;
                }
                if (!k.equals(winterKey)) {
                    allWinter = false;
                }
                idx++;
            }
        }

        if (allWinter) {
            return null;
        }
        if (allSame) {
            return samples[0];
        }
        return String.join(";", samples);
    }
}
