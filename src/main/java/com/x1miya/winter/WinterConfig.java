package com.x1miya.winter;

import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import org.bukkit.World;
import org.bukkit.configuration.file.FileConfiguration;

public final class WinterConfig {

    private volatile boolean enabled = true;
    private volatile String language = "en";
    private volatile Set<String> allowedWorlds = Collections.emptySet();
    private volatile boolean convertBiomes = true;
    private volatile String winterBiomeKey = "snowy_taiga";
    private volatile boolean restoreMode = false;
    private volatile boolean springThaw = true;
    private volatile int thawChecksPerPlayer = 10;
    private volatile boolean eternalStorm = false;
    private volatile boolean weatherCycle = true;
    private volatile int stormMinutes = 8;
    private volatile int clearMinutes = 16;
    private volatile boolean blizzardEnabled = true;
    private volatile double blizzardChance = 0.30;
    private volatile int blizzardDurationMinutes = 4;
    private volatile int blizzardSnowMultiplier = 2;
    private volatile boolean blizzardWindPush = true;
    private volatile boolean blizzardSlowness = true;
    private volatile boolean blizzardFreezeDamage = false;
    private volatile boolean blizzardWindSound = true;
    private volatile boolean freezeMechanic = true;
    private volatile boolean freezeDamage = false;
    private volatile int freezeHeatLight = 10;
    private volatile boolean breathVapor = true;
    private volatile boolean blizzardWind = true;
    private volatile boolean accumulateSnow = true;
    private volatile boolean freezeWater = true;
    private volatile int maxSnowLayers = 4;
    private volatile int maxSnowBlocks = 5;
    private volatile int maxBlockLight = 11;
    private volatile int snowChecksPerPlayer = 6;
    private volatile int snowRadius = 28;
    private volatile boolean spawnSnowmen = true;
    private volatile int maxGolemsNearPlayer = 3;
    private volatile boolean snowballCombatAlways = false;
    private volatile double playerSnowballDamage = 2.0;
    private volatile double golemSnowballDamage = 1.0;
    private volatile boolean snowballPvp = true;
    private volatile int slownessTicks = 30;
    private volatile int slownessAmplifier = 0;
    private volatile boolean snowballParticles = true;
    private volatile boolean snowballExtinguishFire = true;
    private volatile boolean santaEnabled = true;
    private volatile List<String> letterTitles = List.of(
        "письмо деду", "деду морозу", "деду мор", "дед мороз", "письмо санте",
        "почта деда", "лист діду", "діду морозу", "дід мороз", "санта", "santa"
    );
    private volatile int wishCooldownHours = 24;
    private volatile boolean santaBypassAdminCooldown = true;
    private volatile boolean santaNightOnly = true;
    private volatile int santaMinDeliveryDelaySeconds = 45;
    private volatile int santaMaxDeliveryDelaySeconds = 120;
    private volatile int santaClusterRadius = 100;
    private volatile boolean santaAiEnabled = false;
    private volatile String geminiApiKey = "";
    private volatile String geminiModel = "gemini-3.1-flash-lite";
    private volatile int santaMaxGiftItems = 3;
    private volatile int santaMaxItemAmount = 32;
    private volatile int santaMaxRareAmount = 4;
    private volatile Set<String> santaBlacklist = Collections.emptySet();

    public void load(FileConfiguration cfg) {
        enabled = cfg.getBoolean("enabled", true);
        String rawLang = cfg.getString("language", "en");
        language = (rawLang != null && rawLang.trim().toLowerCase(Locale.ROOT).startsWith("ru")) ? "ru" : "en";

        List<String> rawWorlds = cfg.getStringList("worlds");
        if (rawWorlds == null || rawWorlds.isEmpty()) {
            allowedWorlds = Collections.emptySet();
        } else {
            Set<String> set = new HashSet<>();
            for (String w : rawWorlds) {
                if (w != null && !w.isBlank()) {
                    set.add(w.trim());
                }
            }
            allowedWorlds = Collections.unmodifiableSet(set);
        }

        convertBiomes = cfg.getBoolean("convert-biomes", true);
        String rawBiome = cfg.getString("winter-biome", "snowy_taiga");
        winterBiomeKey = (rawBiome == null || rawBiome.isBlank())
            ? "snowy_taiga"
            : rawBiome.trim().toLowerCase(Locale.ROOT);
        restoreMode = cfg.getBoolean("restore-mode", false);
        springThaw = cfg.getBoolean("spring-thaw", true);
        thawChecksPerPlayer = clamp(cfg.getInt("thaw-checks-per-player", 10), 1, 64);
        eternalStorm = cfg.getBoolean("eternal-storm", false);
        weatherCycle = cfg.getBoolean("weather-cycle", true);
        stormMinutes = clamp(cfg.getInt("storm-minutes", 8), 1, 120);
        clearMinutes = clamp(cfg.getInt("clear-minutes", 16), 1, 120);
        blizzardEnabled = cfg.getBoolean("blizzard.enabled", true);
        blizzardChance = Math.max(0.0, Math.min(1.0, cfg.getDouble("blizzard.chance", 0.30)));
        blizzardDurationMinutes = clamp(cfg.getInt("blizzard.duration-minutes", 4), 1, 60);
        blizzardSnowMultiplier = clamp(cfg.getInt("blizzard.snow-multiplier", 2), 1, 4);
        blizzardWindPush = cfg.getBoolean("blizzard.wind-push", true);
        blizzardSlowness = cfg.getBoolean("blizzard.slowness", true);
        blizzardFreezeDamage = cfg.getBoolean("blizzard.freeze-damage", false);
        blizzardWindSound = cfg.getBoolean("blizzard.wind-sound", true);
        freezeMechanic = cfg.getBoolean("freeze-mechanic", true);
        freezeDamage = cfg.getBoolean("freeze-damage", false);
        freezeHeatLight = clamp(cfg.getInt("freeze-heat-light", 10), 1, 15);
        breathVapor = cfg.getBoolean("breath-vapor", true);
        blizzardWind = cfg.getBoolean("blizzard-wind", true);
        accumulateSnow = cfg.getBoolean("accumulate-snow", true);
        freezeWater = cfg.getBoolean("freeze-water", true);
        maxSnowLayers = clamp(cfg.getInt("max-snow-layers", 4), 1, 8);
        maxSnowBlocks = clamp(cfg.getInt("max-snow-blocks", 5), 1, 16);
        maxBlockLight = clamp(cfg.getInt("max-block-light", 11), 0, 15);
        snowChecksPerPlayer = clamp(cfg.getInt("snow-checks-per-player", 6), 1, 64);
        snowRadius = clamp(cfg.getInt("snow-radius", 28), 6, 96);
        spawnSnowmen = cfg.getBoolean("spawn-snowmen", true);
        maxGolemsNearPlayer = clamp(cfg.getInt("max-golems-near-player", 3), 0, 32);
        snowballCombatAlways = cfg.getBoolean("snowball-combat-always", false);
        playerSnowballDamage = Math.max(0.0, cfg.getDouble("player-snowball-damage", 2.0));
        golemSnowballDamage = Math.max(0.0, cfg.getDouble("golem-snowball-damage", 1.0));
        snowballPvp = cfg.getBoolean("snowball-pvp", true);
        slownessTicks = Math.max(0, cfg.getInt("slowness-ticks", 30));
        slownessAmplifier = clamp(cfg.getInt("slowness-amplifier", 0), 0, 5);
        snowballParticles = cfg.getBoolean("snowball-particles", true);
        snowballExtinguishFire = cfg.getBoolean("snowball-extinguish-fire", true);

        santaEnabled = cfg.getBoolean("santa.enabled", true);
        List<String> rawTitles = cfg.getStringList("santa.letter-titles");
        if (rawTitles != null && !rawTitles.isEmpty()) {
            letterTitles = List.copyOf(rawTitles);
        }
        wishCooldownHours = clamp(cfg.getInt("santa.wish-cooldown-hours", 24), 0, 720);
        santaBypassAdminCooldown = cfg.getBoolean("santa.bypass-admin-cooldown", true);
        santaNightOnly = cfg.getBoolean("santa.night-only", true);
        santaMinDeliveryDelaySeconds = clamp(cfg.getInt("santa.min-delivery-delay-seconds", 45), 0, 1800);
        santaMaxDeliveryDelaySeconds = clamp(cfg.getInt("santa.max-delivery-delay-seconds", 120), santaMinDeliveryDelaySeconds, 3600);
        santaClusterRadius = clamp(cfg.getInt("santa.cluster-radius", 100), 16, 512);
        santaAiEnabled = cfg.getBoolean("santa.ai-enabled", false);
        String rawKey = cfg.getString("santa.gemini-api-key", "");
        geminiApiKey = rawKey == null ? "" : rawKey.trim();
        String rawModel = cfg.getString("santa.gemini-model", "gemini-3.1-flash-lite");
        geminiModel = (rawModel == null || rawModel.isBlank()) ? "gemini-3.1-flash-lite" : rawModel.trim();
        santaMaxGiftItems = clamp(cfg.getInt("santa.max-gift-items", 3), 1, 9);
        santaMaxItemAmount = clamp(cfg.getInt("santa.max-item-amount", 32), 1, 64);
        santaMaxRareAmount = clamp(cfg.getInt("santa.max-rare-amount", 4), 1, 16);
        List<String> rawBl = cfg.getStringList("santa.blacklist");
        if (rawBl == null || rawBl.isEmpty()) {
            santaBlacklist = Collections.emptySet();
        } else {
            Set<String> set = new HashSet<>();
            for (String s : rawBl) {
                if (s != null && !s.isBlank()) {
                    set.add(s.trim().toUpperCase(Locale.ROOT));
                }
            }
            santaBlacklist = Collections.unmodifiableSet(set);
        }
    }

    public boolean isWorldAllowed(World world) {
        if (world == null || world.getEnvironment() != World.Environment.NORMAL) {
            return false;
        }
        Set<String> filter = allowedWorlds;
        return filter.isEmpty() || filter.contains(world.getName());
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }
    public String getLanguage() { return language; }
    public boolean isRussian() { return "ru".equals(language); }

    public boolean isConvertBiomes() { return convertBiomes; }
    public String getWinterBiomeKey() { return winterBiomeKey; }

    public boolean isRestoreMode() { return restoreMode; }
    public void setRestoreMode(boolean restoreMode) { this.restoreMode = restoreMode; }

    public boolean isSpringThaw() { return springThaw; }
    public int getThawChecksPerPlayer() { return thawChecksPerPlayer; }

    public boolean isEternalStorm() { return eternalStorm; }
    public boolean isWeatherCycle() { return weatherCycle; }
    public int getStormMinutes() { return stormMinutes; }
    public int getClearMinutes() { return clearMinutes; }
    public boolean isBlizzardEnabled() { return blizzardEnabled; }
    public double getBlizzardChance() { return blizzardChance; }
    public int getBlizzardDurationMinutes() { return blizzardDurationMinutes; }
    public int getBlizzardSnowMultiplier() { return blizzardSnowMultiplier; }
    public boolean isBlizzardWindPush() { return blizzardWindPush; }
    public boolean isBlizzardSlowness() { return blizzardSlowness; }
    public boolean isBlizzardFreezeDamage() { return blizzardFreezeDamage; }
    public boolean isBlizzardWindSound() { return blizzardWindSound; }
    public boolean isFreezeMechanic() { return freezeMechanic; }
    public boolean isFreezeDamage() { return freezeDamage; }
    public int getFreezeHeatLight() { return freezeHeatLight; }
    public boolean isBreathVapor() { return breathVapor; }
    public boolean isBlizzardWind() { return blizzardWind; }
    public boolean isAccumulateSnow() { return accumulateSnow; }
    public boolean isFreezeWater() { return freezeWater; }
    public int getMaxSnowLayers() { return maxSnowLayers; }
    public void setMaxSnowLayers(int maxSnowLayers) { this.maxSnowLayers = clamp(maxSnowLayers, 1, 8); }
    public int getMaxSnowBlocks() { return maxSnowBlocks; }
    public int getMaxBlockLight() { return maxBlockLight; }
    public int getSnowChecksPerPlayer() { return snowChecksPerPlayer; }
    public int getSnowRadius() { return snowRadius; }
    public boolean isSpawnSnowmen() { return spawnSnowmen; }
    public int getMaxGolemsNearPlayer() { return maxGolemsNearPlayer; }
    public boolean isSnowballCombatAlways() { return snowballCombatAlways; }
    public double getPlayerSnowballDamage() { return playerSnowballDamage; }
    public double getGolemSnowballDamage() { return golemSnowballDamage; }
    public boolean isSnowballPvp() { return snowballPvp; }
    public int getSlownessTicks() { return slownessTicks; }
    public int getSlownessAmplifier() { return slownessAmplifier; }
    public boolean isSnowballParticles() { return snowballParticles; }
    public boolean isSnowballExtinguishFire() { return snowballExtinguishFire; }
    public boolean isSantaEnabled() { return santaEnabled; }
    public List<String> getLetterTitles() { return letterTitles; }
    public int getWishCooldownHours() { return wishCooldownHours; }
    public boolean isSantaBypassAdminCooldown() { return santaBypassAdminCooldown; }
    public boolean isSantaNightOnly() { return santaNightOnly; }
    public int getSantaMinDeliveryDelaySeconds() { return santaMinDeliveryDelaySeconds; }
    public int getSantaMaxDeliveryDelaySeconds() { return santaMaxDeliveryDelaySeconds; }
    public int getSantaClusterRadius() { return santaClusterRadius; }
    public boolean isSantaAiEnabled() { return santaAiEnabled; }
    public String getGeminiApiKey() { return geminiApiKey; }
    public String getGeminiModel() { return geminiModel; }
    public int getSantaMaxGiftItems() { return santaMaxGiftItems; }
    public int getSantaMaxItemAmount() { return santaMaxItemAmount; }
    public int getSantaMaxRareAmount() { return santaMaxRareAmount; }
    public Set<String> getSantaBlacklist() { return santaBlacklist; }
}
