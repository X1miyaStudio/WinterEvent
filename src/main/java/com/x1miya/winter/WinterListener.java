package com.x1miya.winter;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Snowball;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.weather.WeatherChangeEvent;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

public final class WinterListener implements Listener {

    private final WinterConfig config;
    private final BiomeManager biomeManager;
    private final SantaManager santaManager;

    public WinterListener(WinterConfig config, BiomeManager biomeManager, SantaManager santaManager) {
        this.config = config;
        this.biomeManager = biomeManager;
        this.santaManager = santaManager;
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onInventoryClose(InventoryCloseEvent event) {
        if (!(event.getPlayer() instanceof Player player)) {
            return;
        }
        String title = event.getView() == null ? null : event.getView().getTitle();
        santaManager.processContainerLetter(player, event.getInventory(), title);
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onChunkLoad(ChunkLoadEvent event) {
        if (config.isEnabled() && config.isConvertBiomes()) {
            biomeManager.convertChunkToWinter(event.getChunk());
        } else if (config.isRestoreMode()) {
            biomeManager.restoreChunkFromBackup(event.getChunk());
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onWeatherChange(WeatherChangeEvent event) {
        if (config.isEnabled() && config.isEternalStorm()
            && config.isWorldAllowed(event.getWorld())
            && !event.toWeatherState()) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onSnowballDamage(EntityDamageByEntityEvent event) {
        if (!config.isEnabled() && !config.isSnowballCombatAlways()) {
            return;
        }
        if (!(event.getDamager() instanceof Snowball snowball)) {
            return;
        }
        Entity victim = event.getEntity();
        if (!config.isWorldAllowed(victim.getWorld())) {
            return;
        }
        if (config.isSnowballExtinguishFire() && victim.getFireTicks() > 0) {
            extinguishEntity(victim);
        }
        if (victim instanceof Player && !config.isSnowballPvp()) {
            return;
        }

        double dmg = (snowball.getShooter() instanceof Player)
            ? config.getPlayerSnowballDamage()
            : config.getGolemSnowballDamage();
        if (dmg > event.getDamage()) {
            event.setDamage(dmg);
        }

        int slowTicks = config.getSlownessTicks();
        if (slowTicks > 0 && victim instanceof LivingEntity living) {
            living.addPotionEffect(new PotionEffect(
                PotionEffectType.SLOWNESS,
                slowTicks,
                config.getSlownessAmplifier(),
                false,
                false,
                true
            ));
        }

        if (config.isSnowballParticles()) {
            Location vl = victim.getLocation();
            victim.getWorld().spawnParticle(
                Particle.SNOWFLAKE,
                vl.getX(),
                vl.getY() + 1.1,
                vl.getZ(),
                10,
                0.3,
                0.4,
                0.3,
                0.08
            );
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onSnowballHit(ProjectileHitEvent event) {
        if (!config.isEnabled() && !config.isSnowballCombatAlways()) {
            return;
        }
        if (!config.isSnowballExtinguishFire()) {
            return;
        }
        if (!(event.getEntity() instanceof Snowball snowball)) {
            return;
        }
        if (!config.isWorldAllowed(snowball.getWorld())) {
            return;
        }
        Entity hitEntity = event.getHitEntity();
        if (hitEntity != null && hitEntity.getFireTicks() > 0) {
            extinguishEntity(hitEntity);
            return;
        }
        Block hitBlock = event.getHitBlock();
        if (hitBlock == null) {
            return;
        }
        if (tryExtinguishFireBlock(hitBlock)) {
            return;
        }
        BlockFace face = event.getHitBlockFace();
        if (face != null) {
            if (tryExtinguishFireBlock(hitBlock.getRelative(face))) {
                return;
            }
        }
        // Also check directly above the struck block (common when throwing snowballs at ground fire)
        tryExtinguishFireBlock(hitBlock.getRelative(BlockFace.UP));
    }

    private static void extinguishEntity(Entity entity) {
        entity.setFireTicks(0);
        Location loc = entity.getLocation();
        entity.getWorld().playSound(loc, Sound.BLOCK_FIRE_EXTINGUISH, 0.65f, 1.35f);
        entity.getWorld().spawnParticle(
            Particle.WHITE_SMOKE,
            loc.getX(),
            loc.getY() + 1.0,
            loc.getZ(),
            8,
            0.3,
            0.4,
            0.3,
            0.03
        );
    }

    private static boolean tryExtinguishFireBlock(Block b) {
        if (b == null) {
            return false;
        }
        Material m = b.getType();
        if (m != Material.FIRE && m != Material.SOUL_FIRE) {
            return false;
        }
        b.setType(Material.AIR, true);
        Location loc = b.getLocation();
        b.getWorld().playSound(loc, Sound.BLOCK_FIRE_EXTINGUISH, 0.55f, 1.5f);
        b.getWorld().spawnParticle(
            Particle.WHITE_SMOKE,
            loc.getX() + 0.5,
            loc.getY() + 0.35,
            loc.getZ() + 0.5,
            6,
            0.22,
            0.18,
            0.22,
            0.02
        );
        return true;
    }
}
