package com.x1miya.winter;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.entity.BlockDisplay;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Horse;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.Transformation;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;

public final class SantaSleighSequence {

    private static final int PHASE_FLY_IN = 0;      // 70 ticks (3.5s)
    private static final int PHASE_WALK_TO = 1;     // 50 ticks (2.5s)
    private static final int PHASE_DELIVER = 2;     // 60 ticks (3.0s)
    private static final int PHASE_WALK_BACK = 3;   // 50 ticks (2.5s)
    private static final int PHASE_TAKEOFF = 4;     // 70 ticks (3.5s)

    private final WinterPlugin plugin;
    private final SantaManager santaManager;
    private final Player player;
    private final Location dropPoint;
    private final Runnable onDeliverGift;
    private final Runnable onFinished;

    private final List<Entity> allEntities = new ArrayList<>();
    private final List<BlockDisplay> sleighParts = new ArrayList<>();
    private final List<Horse> reindeer = new ArrayList<>();
    private LivingEntity santa;
    private BukkitTask animTask;

    private World world;
    private Location landLoc;
    private Location approachStart;
    private Location takeoffEnd;
    private Location santaSeatOffset;
    private Location santaStandSpot;
    private float flightYaw;

    private int phase = PHASE_FLY_IN;
    private int phaseTick = 0;
    private boolean giftDelivered = false;
    private boolean cleanedUp = false;

    public SantaSleighSequence(
        WinterPlugin plugin,
        SantaManager santaManager,
        Player player,
        Location dropPoint,
        Runnable onDeliverGift,
        Runnable onFinished
    ) {
        this.plugin = plugin;
        this.santaManager = santaManager;
        this.player = player;
        this.dropPoint = dropPoint;
        this.onDeliverGift = onDeliverGift;
        this.onFinished = onFinished;
    }

    public boolean start() {
        Location focus = resolveFocusLocation();
        if (focus == null || focus.getWorld() == null) {
            return false;
        }
        this.world = focus.getWorld();

        // Pick an open landing spot ~8 blocks away from the player/container without breaking any blocks
        this.landLoc = findSafeLandingSpot(focus);
        // Sleigh approaches from one side and takes off continuing forward smoothly
        double dx = focus.getX() - landLoc.getX();
        double dz = focus.getZ() - landLoc.getZ();
        // Perpendicular tangent flight direction so the sleigh sweeps cleanly past the player
        double len = Math.hypot(dx, dz);
        double dirX = (len > 0.1) ? (-dz / len) : 1.0;
        double dirZ = (len > 0.1) ? (dx / len) : 0.0;
        this.flightYaw = (float) Math.toDegrees(Math.atan2(-dirX, dirZ));

        this.approachStart = new Location(
            world,
            landLoc.getX() - dirX * 26.0,
            landLoc.getY() + 18.0,
            landLoc.getZ() - dirZ * 26.0,
            flightYaw,
            18.0f
        );
        this.takeoffEnd = new Location(
            world,
            landLoc.getX() + dirX * 28.0,
            landLoc.getY() + 22.0,
            landLoc.getZ() + dirZ * 28.0,
            flightYaw,
            -22.0f
        );

        // Santa's seat sits slightly above sleigh floor
        this.santaSeatOffset = new Location(world, landLoc.getX(), landLoc.getY() + 0.65, landLoc.getZ(), flightYaw, 0.0f);
        this.santaStandSpot = computeStandSpot(focus, landLoc);

        spawnSleighModel(approachStart);
        spawnReindeer(approachStart);
        this.santa = santaManager.spawnSantaEntity(world, approachStart.clone().add(0, 0.65, 0));
        if (this.santa != null) {
            allEntities.add(this.santa);
        }

        if (player != null && player.isOnline()) {
            player.sendMessage("§c[Дед Мороз] §7*В небе слышен звон колокольчиков...*");
        }
        world.playSound(landLoc, Sound.BLOCK_NOTE_BLOCK_CHIME, 1.2f, 1.15f);

        this.animTask = plugin.getServer().getScheduler().runTaskTimer(plugin, this::tick, 1L, 1L);
        return true;
    }

    private void tick() {
        if (cleanedUp) {
            return;
        }
        phaseTick++;

        switch (phase) {
            case PHASE_FLY_IN -> tickFlyIn();
            case PHASE_WALK_TO -> tickWalkTo();
            case PHASE_DELIVER -> tickDeliver();
            case PHASE_WALK_BACK -> tickWalkBack();
            case PHASE_TAKEOFF -> tickTakeoff();
            default -> cleanup();
        }
    }

    private void tickFlyIn() {
        double t = Math.min(1.0, phaseTick / 70.0);
        // Smooth ease-out landing curve
        double ease = 1.0 - Math.pow(1.0 - t, 3.0);
        double x = lerp(approachStart.getX(), landLoc.getX(), ease);
        double y = lerp(approachStart.getY(), landLoc.getY(), ease) + Math.sin(t * Math.PI) * 1.5;
        double z = lerp(approachStart.getZ(), landLoc.getZ(), ease);
        float pitch = (float) lerp(18.0, 0.0, ease);

        Location cur = new Location(world, x, y, z, flightYaw, pitch);
        moveSleigh(cur, true);

        if (phaseTick % 2 == 0) {
            spawnSleighTrail(cur);
        }
        if (phaseTick == 20 || phaseTick == 45 || phaseTick == 68) {
            world.playSound(cur, Sound.BLOCK_NOTE_BLOCK_CHIME, 1.0f, 1.0f + (phaseTick * 0.005f));
        }

        if (phaseTick >= 70) {
            // Park sleigh flat on the landing spot
            Location parked = new Location(world, landLoc.getX(), landLoc.getY(), landLoc.getZ(), flightYaw, 0.0f);
            moveSleigh(parked, false);
            this.santaSeatOffset = parked.clone().add(0, 0.65, 0);
            Location focus = resolveFocusLocation();
            if (focus != null) {
                this.santaStandSpot = computeStandSpot(focus, landLoc);
            }
            phase = PHASE_WALK_TO;
            phaseTick = 0;
        }
    }

    private void tickWalkTo() {
        double t = Math.min(1.0, phaseTick / 50.0);
        double ease = smoothStep(t);
        Location start = santaSeatOffset;
        Location end = santaStandSpot;
        double x = lerp(start.getX(), end.getX(), ease);
        double z = lerp(start.getZ(), end.getZ(), ease);
        double groundY = sampleWalkY(x, z, lerp(start.getY(), end.getY(), ease));
        double bob = Math.abs(Math.sin(phaseTick * 0.45)) * 0.12;
        float yaw = lookYaw(x, z, end.getX(), end.getZ());

        if (santa != null && santa.isValid()) {
            santa.teleport(new Location(world, x, groundY + bob, z, yaw, 0.0f));
        }
        if (phaseTick % 6 == 0) {
            world.spawnParticle(Particle.SNOWFLAKE, x, groundY + 0.15, z, 3, 0.18, 0.08, 0.18, 0.01);
        }

        if (phaseTick >= 50) {
            phase = PHASE_DELIVER;
            phaseTick = 0;
        }
    }

    private void tickDeliver() {
        if (phaseTick == 1 && !giftDelivered) {
            giftDelivered = true;
            Location focus = resolveFocusLocation();
            if (santa != null && santa.isValid() && focus != null) {
                Location sl = santa.getLocation();
                float yaw = lookYaw(sl.getX(), sl.getZ(), focus.getX(), focus.getZ());
                santa.teleport(new Location(world, sl.getX(), sl.getY(), sl.getZ(), yaw, 0.0f));
            }
            if (onDeliverGift != null) {
                onDeliverGift.run();
            }
        }
        if (phaseTick % 10 == 0 && santa != null && santa.isValid()) {
            Location sl = santa.getLocation();
            world.spawnParticle(Particle.SNOWFLAKE, sl.getX(), sl.getY() + 1.4, sl.getZ(), 6, 0.4, 0.4, 0.4, 0.02);
        }
        if (phaseTick >= 60) {
            phase = PHASE_WALK_BACK;
            phaseTick = 0;
        }
    }

    private void tickWalkBack() {
        double t = Math.min(1.0, phaseTick / 50.0);
        double ease = smoothStep(t);
        Location start = santaStandSpot;
        Location end = santaSeatOffset;
        double x = lerp(start.getX(), end.getX(), ease);
        double z = lerp(start.getZ(), end.getZ(), ease);
        double groundY = sampleWalkY(x, z, lerp(start.getY(), end.getY(), ease));
        double bob = Math.abs(Math.sin(phaseTick * 0.45)) * 0.12;
        float yaw = lookYaw(x, z, end.getX(), end.getZ());

        if (santa != null && santa.isValid()) {
            santa.teleport(new Location(world, x, groundY + bob, z, yaw, 0.0f));
        }
        if (phaseTick % 6 == 0) {
            world.spawnParticle(Particle.SNOWFLAKE, x, groundY + 0.15, z, 3, 0.18, 0.08, 0.18, 0.01);
        }

        if (phaseTick >= 50) {
            if (player != null && player.isOnline()) {
                player.sendMessage("§c[Дед Мороз] §fДо новых встреч, §e" + player.getName() + "§f! С наступающим!");
            }
            world.playSound(landLoc, Sound.BLOCK_NOTE_BLOCK_CHIME, 1.2f, 1.35f);
            phase = PHASE_TAKEOFF;
            phaseTick = 0;
        }
    }

    private void tickTakeoff() {
        double t = Math.min(1.0, phaseTick / 70.0);
        // Smooth ease-in acceleration into the sky
        double ease = t * t * t;
        double x = lerp(landLoc.getX(), takeoffEnd.getX(), ease);
        double y = lerp(landLoc.getY(), takeoffEnd.getY(), ease);
        double z = lerp(landLoc.getZ(), takeoffEnd.getZ(), ease);
        float pitch = (float) lerp(0.0, -24.0, Math.min(1.0, t * 1.4));

        Location cur = new Location(world, x, y, z, flightYaw, pitch);
        moveSleigh(cur, true);

        if (phaseTick % 2 == 0) {
            spawnSleighTrail(cur);
        }
        if (phaseTick == 15 || phaseTick == 40) {
            world.playSound(cur, Sound.BLOCK_NOTE_BLOCK_CHIME, 1.0f, 1.45f);
        }

        if (phaseTick >= 70) {
            cleanup();
        }
    }

    private void moveSleigh(Location center, boolean includeSanta) {
        for (BlockDisplay bd : sleighParts) {
            if (bd.isValid()) {
                bd.teleport(center);
            }
        }
        double yawRad = Math.toRadians(center.getYaw());
        double fx = -Math.sin(yawRad);
        double fz = Math.cos(yawRad);
        double rx = Math.cos(yawRad);
        double rz = Math.sin(yawRad);
        double pitchRad = Math.toRadians(-center.getPitch());
        double liftY = Math.sin(pitchRad) * 3.1;

        for (int i = 0; i < reindeer.size(); i++) {
            Horse h = reindeer.get(i);
            if (!h.isValid()) {
                continue;
            }
            double side = (i == 0) ? -0.78 : 0.78;
            double hx = center.getX() + fx * 3.3 + rx * side;
            double hy = center.getY() + 0.15 + liftY;
            double hz = center.getZ() + fz * 3.3 + rz * side;
            h.teleport(new Location(world, hx, hy, hz, center.getYaw(), center.getPitch()));
        }

        if (includeSanta && santa != null && santa.isValid()) {
            double sx = center.getX() + fx * 0.15;
            double sy = center.getY() + 0.65;
            double sz = center.getZ() + fz * 0.15;
            santa.teleport(new Location(world, sx, sy, sz, center.getYaw(), 0.0f));
        }
    }

    private void spawnSleighTrail(Location center) {
        double yawRad = Math.toRadians(center.getYaw());
        double fx = -Math.sin(yawRad);
        double fz = Math.cos(yawRad);
        double bx = center.getX() - fx * 1.5;
        double by = center.getY() + 0.5;
        double bz = center.getZ() - fz * 1.5;
        world.spawnParticle(Particle.SNOWFLAKE, bx, by, bz, 8, 0.55, 0.35, 0.55, 0.02);
        world.spawnParticle(Particle.END_ROD, bx, by, bz, 3, 0.45, 0.25, 0.45, 0.01);
    }

    private void spawnSleighModel(Location origin) {
        // Golden runners (полозья)
        addPart(origin, Material.GOLD_BLOCK, -0.84f, 0.07f, 0.00f, 0.14f, 0.14f, 3.10f);
        addPart(origin, Material.GOLD_BLOCK,  0.84f, 0.07f, 0.00f, 0.14f, 0.14f, 3.10f);
        // Curved front runner tips
        addPart(origin, Material.GOLD_BLOCK, -0.84f, 0.24f, 1.58f, 0.14f, 0.34f, 0.26f);
        addPart(origin, Material.GOLD_BLOCK,  0.84f, 0.24f, 1.58f, 0.14f, 0.34f, 0.26f);
        // Wooden struts
        addPart(origin, Material.DARK_OAK_PLANKS, -0.82f, 0.28f, -0.85f, 0.12f, 0.32f, 0.12f);
        addPart(origin, Material.DARK_OAK_PLANKS,  0.82f, 0.28f, -0.85f, 0.12f, 0.32f, 0.12f);
        addPart(origin, Material.DARK_OAK_PLANKS, -0.82f, 0.28f,  0.85f, 0.12f, 0.32f, 0.12f);
        addPart(origin, Material.DARK_OAK_PLANKS,  0.82f, 0.28f,  0.85f, 0.12f, 0.32f, 0.12f);

        // Sleigh red body
        addPart(origin, Material.RED_CONCRETE,  0.00f, 0.48f, -0.05f, 1.76f, 0.18f, 2.50f);
        addPart(origin, Material.RED_CONCRETE, -0.84f, 0.85f, -0.10f, 0.14f, 0.62f, 2.34f);
        addPart(origin, Material.RED_CONCRETE,  0.84f, 0.85f, -0.10f, 0.14f, 0.62f, 2.34f);
        addPart(origin, Material.RED_CONCRETE,  0.00f, 0.88f,  1.08f, 1.76f, 0.68f, 0.16f);
        addPart(origin, Material.RED_CONCRETE,  0.00f, 1.04f, -1.24f, 1.76f, 1.02f, 0.18f);

        // Gold decorative rails & crown
        addPart(origin, Material.GOLD_BLOCK, -0.84f, 1.18f, -0.10f, 0.16f, 0.10f, 2.40f);
        addPart(origin, Material.GOLD_BLOCK,  0.84f, 1.18f, -0.10f, 0.16f, 0.10f, 2.40f);
        addPart(origin, Material.GOLD_BLOCK,  0.00f, 1.24f,  1.10f, 1.82f, 0.12f, 0.20f);
        addPart(origin, Material.GOLD_BLOCK,  0.00f, 1.58f, -1.24f, 1.84f, 0.14f, 0.22f);

        // Wooden seat
        addPart(origin, Material.SPRUCE_PLANKS, 0.00f, 0.66f, 0.15f, 1.50f, 0.22f, 0.52f);

        // Gift boxes in the back of the sleigh
        addPart(origin, Material.LIME_WOOL,       -0.38f, 0.84f, -0.78f, 0.50f, 0.50f, 0.50f);
        addPart(origin, Material.GOLD_BLOCK,       0.34f, 0.87f, -0.76f, 0.44f, 0.56f, 0.44f);
        addPart(origin, Material.LIGHT_BLUE_WOOL,  0.02f, 1.14f, -0.82f, 0.36f, 0.36f, 0.36f);

        // Glowing front lanterns
        addPart(origin, Material.LANTERN, -0.86f, 1.40f, 1.12f, 0.26f, 0.34f, 0.26f);
        addPart(origin, Material.LANTERN,  0.86f, 1.40f, 1.12f, 0.26f, 0.34f, 0.26f);
    }

    private void addPart(Location origin, Material mat, float cx, float cy, float cz, float sx, float sy, float sz) {
        Entity ent = world.spawnEntity(origin, EntityType.BLOCK_DISPLAY);
        if (!(ent instanceof BlockDisplay bd)) {
            if (ent != null) {
                ent.remove();
            }
            return;
        }
        bd.addScoreboardTag(SantaManager.SANTA_TAG);
        bd.setBlock(mat.createBlockData());
        bd.setTransformation(new Transformation(
            new Vector3f(cx - sx * 0.5f, cy - sy * 0.5f, cz - sz * 0.5f),
            new AxisAngle4f(0.0f, 0.0f, 1.0f, 0.0f),
            new Vector3f(sx, sy, sz),
            new AxisAngle4f(0.0f, 0.0f, 1.0f, 0.0f)
        ));
        bd.setTeleportDuration(2);
        sleighParts.add(bd);
        allEntities.add(bd);
    }

    private void spawnReindeer(Location origin) {
        for (int i = 0; i < 2; i++) {
            Entity ent = world.spawnEntity(origin, EntityType.HORSE);
            if (!(ent instanceof Horse h)) {
                if (ent != null) {
                    ent.remove();
                }
                continue;
            }
            h.addScoreboardTag(SantaManager.SANTA_TAG);
            h.setAdult();
            h.setColor(i == 0 ? Horse.Color.BROWN : Horse.Color.CHESTNUT);
            h.setAI(false);
            h.setGravity(false);
            h.setInvulnerable(true);
            h.setSilent(true);
            h.setRemoveWhenFarAway(true);
            reindeer.add(h);
            allEntities.add(h);
        }
    }

    private Location resolveFocusLocation() {
        if (dropPoint != null && dropPoint.getWorld() != null) {
            return dropPoint.clone();
        }
        if (player != null && player.isOnline()) {
            return player.getLocation();
        }
        return null;
    }

    private Location findSafeLandingSpot(Location focus) {
        World w = focus.getWorld();
        ThreadLocalRandom rng = ThreadLocalRandom.current();
        double baseAngle = rng.nextDouble(0.0, Math.PI * 2.0);
        for (int i = 0; i < 12; i++) {
            double ang = baseAngle + (i * Math.PI / 6.0);
            int lx = focus.getBlockX() + (int) Math.round(Math.cos(ang) * 8.0);
            int lz = focus.getBlockZ() + (int) Math.round(Math.sin(ang) * 8.0);
            if (!w.isChunkLoaded(lx >> 4, lz >> 4)) {
                continue;
            }
            int topY = w.getHighestBlockYAt(lx, lz);
            if (Math.abs(topY - focus.getBlockY()) <= 6) {
                return new Location(w, lx + 0.5, topY + 1.0, lz + 0.5);
            }
        }
        int fx = focus.getBlockX() + 7;
        int fz = focus.getBlockZ();
        int topY = w.getHighestBlockYAt(fx, fz);
        return new Location(w, fx + 0.5, Math.max(focus.getY(), topY + 1.0), fz + 0.5);
    }

    private Location computeStandSpot(Location focus, Location sleighLoc) {
        double dx = sleighLoc.getX() - focus.getX();
        double dz = sleighLoc.getZ() - focus.getZ();
        double dist = Math.hypot(dx, dz);
        double ox = (dist > 0.1) ? (dx / dist) * 2.2 : 2.2;
        double oz = (dist > 0.1) ? (dz / dist) * 2.2 : 0.0;
        double sx = focus.getX() + ox;
        double sz = focus.getZ() + oz;
        double sy = sampleWalkY(sx, sz, focus.getY());
        return new Location(world, sx, sy, sz);
    }

    private double sampleWalkY(double x, double z, double fallbackY) {
        int bx = (int) Math.floor(x);
        int bz = (int) Math.floor(z);
        if (!world.isChunkLoaded(bx >> 4, bz >> 4)) {
            return fallbackY;
        }
        int topY = world.getHighestBlockYAt(bx, bz);
        if (Math.abs((topY + 1) - fallbackY) <= 4) {
            return topY + 1.0;
        }
        return fallbackY;
    }

    private static float lookYaw(double fromX, double fromZ, double toX, double toZ) {
        return (float) Math.toDegrees(Math.atan2(-(toX - fromX), toZ - fromZ));
    }

    private static double lerp(double a, double b, double t) {
        return a + (b - a) * t;
    }

    private static double smoothStep(double t) {
        return t * t * (3.0 - 2.0 * t);
    }

    public void cleanup() {
        if (cleanedUp) {
            return;
        }
        cleanedUp = true;
        if (animTask != null) {
            animTask.cancel();
            animTask = null;
        }
        for (Entity e : allEntities) {
            try {
                if (e != null && e.isValid()) {
                    e.remove();
                }
            } catch (Throwable ignored) {
            }
        }
        allEntities.clear();
        sleighParts.clear();
        reindeer.clear();
        santa = null;
        if (onFinished != null) {
            onFinished.run();
        }
    }
}
