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

    public static final class DeliveryStop {
        public final Player player;
        public final Location dropPoint;
        public final Runnable onDeliver;

        public DeliveryStop(Player player, Location dropPoint, Runnable onDeliver) {
            this.player = player;
            this.dropPoint = dropPoint;
            this.onDeliver = onDeliver;
        }

        public Location resolveFocus() {
            if (dropPoint != null && dropPoint.getWorld() != null) {
                return dropPoint.clone();
            }
            if (player != null && player.isOnline()) {
                return player.getLocation();
            }
            return null;
        }
    }

    private static final int PHASE_FLY_IN = 0;       // 70 ticks (3.5s)
    private static final int PHASE_WALK_TO = 1;      // 45 ticks (2.25s)
    private static final int PHASE_DELIVER = 2;      // 55 ticks (2.75s)
    private static final int PHASE_WALK_BACK = 3;    // 45 ticks (2.25s)
    private static final int PHASE_HOP_SLEIGH = 4;   // 65 ticks (3.25s) fly sleigh to next distant stop
    private static final int PHASE_TAKEOFF = 5;      // 70 ticks (3.5s)

    private static final double SANTA_SEAT_Y = 0.35;
    private static final double WALK_MAX_DIST = 18.0;

    private final WinterPlugin plugin;
    private final SantaManager santaManager;
    private final List<DeliveryStop> stops;
    private final Runnable onFinished;

    private final List<Entity> allEntities = new ArrayList<>();
    private final List<BlockDisplay> sleighParts = new ArrayList<>();
    private final List<Horse> reindeer = new ArrayList<>();
    private BlockDisplay seatMount;
    private LivingEntity santa;
    private BukkitTask animTask;

    private World world;
    private int currentStopIndex = 0;
    private Location landLoc;
    private Location flightStart;
    private Location flightEnd;
    private Location walkStart;
    private Location walkEnd;
    private Location santaSeatLoc;
    private float flightYaw;

    private int phase = PHASE_FLY_IN;
    private int phaseTick = 0;
    private boolean stopDelivered = false;
    private boolean cleanedUp = false;

    public SantaSleighSequence(
        WinterPlugin plugin,
        SantaManager santaManager,
        List<DeliveryStop> stops,
        Runnable onFinished
    ) {
        this.plugin = plugin;
        this.santaManager = santaManager;
        this.stops = new ArrayList<>(stops);
        this.onFinished = onFinished;
    }

    public Location getCurrentAnchor() {
        if (landLoc != null) {
            return landLoc;
        }
        if (!stops.isEmpty()) {
            return stops.get(0).resolveFocus();
        }
        return null;
    }

    public boolean start() {
        if (stops.isEmpty()) {
            return false;
        }
        Location focus = stops.get(0).resolveFocus();
        if (focus == null || focus.getWorld() == null) {
            return false;
        }
        this.world = focus.getWorld();
        this.landLoc = findSafeLandingSpot(focus);

        double[] dir = chooseClearFlightDir(landLoc, focus);
        double dirX = dir[0];
        double dirZ = dir[1];
        this.flightYaw = (float) Math.toDegrees(Math.atan2(-dirX, dirZ));

        this.flightStart = new Location(
            world,
            landLoc.getX() - dirX * 26.0,
            landLoc.getY() + 18.0,
            landLoc.getZ() - dirZ * 26.0,
            flightYaw,
            18.0f
        );
        this.flightEnd = landLoc.clone();
        this.santaSeatLoc = new Location(world, landLoc.getX(), landLoc.getY() + SANTA_SEAT_Y, landLoc.getZ(), flightYaw, 0.0f);

        spawnSleighModel(flightStart);
        spawnReindeer(flightStart);
        this.seatMount = spawnSeatMount(flightStart);
        this.santa = santaManager.spawnSantaEntity(world, flightStart.clone().add(0, SANTA_SEAT_Y, 0));
        if (this.santa != null) {
            allEntities.add(this.santa);
            mountSantaInSleigh(flightStart);
        }

        notifyStopPlayers(WinterMessages.sleighBells(santaManager.getConfig()));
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
            case PHASE_HOP_SLEIGH -> tickHopSleigh();
            case PHASE_TAKEOFF -> tickTakeoff();
            default -> cleanup();
        }
    }

    private void tickFlyIn() {
        double t = Math.min(1.0, phaseTick / 70.0);
        double ease = 1.0 - Math.pow(1.0 - t, 3.0);
        double x = lerp(flightStart.getX(), landLoc.getX(), ease);
        double y = lerp(flightStart.getY(), landLoc.getY(), ease) + Math.sin(t * Math.PI) * 1.5;
        double z = lerp(flightStart.getZ(), landLoc.getZ(), ease);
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
            parkSleighAndWalkToCurrentStop();
        }
    }

    private void parkSleighAndWalkToCurrentStop() {
        Location parked = new Location(world, landLoc.getX(), landLoc.getY(), landLoc.getZ(), flightYaw, 0.0f);
        moveSleigh(parked, false);
        this.santaSeatLoc = parked.clone().add(0, SANTA_SEAT_Y, 0);

        dismountSanta();
        DeliveryStop stop = stops.get(currentStopIndex);
        Location focus = stop.resolveFocus();
        this.walkStart = santaSeatLoc.clone();
        this.walkEnd = (focus != null) ? computeStandSpot(focus, landLoc) : landLoc.clone().add(2, 0, 0);
        this.stopDelivered = false;
        this.phase = PHASE_WALK_TO;
        this.phaseTick = 0;
    }

    private void tickWalkTo() {
        double t = Math.min(1.0, phaseTick / 45.0);
        double ease = smoothStep(t);
        double x = lerp(walkStart.getX(), walkEnd.getX(), ease);
        double z = lerp(walkStart.getZ(), walkEnd.getZ(), ease);
        double groundY = sampleWalkY(x, z, lerp(walkStart.getY(), walkEnd.getY(), ease));
        double bob = Math.abs(Math.sin(phaseTick * 0.45)) * 0.11;
        float yaw = lookYaw(x, z, walkEnd.getX(), walkEnd.getZ());

        if (santa != null && santa.isValid()) {
            santa.teleport(new Location(world, x, groundY + bob, z, yaw, 0.0f));
        }
        if (phaseTick % 6 == 0) {
            world.spawnParticle(Particle.SNOWFLAKE, x, groundY + 0.15, z, 3, 0.18, 0.08, 0.18, 0.01);
        }

        if (phaseTick >= 45) {
            phase = PHASE_DELIVER;
            phaseTick = 0;
        }
    }

    private void tickDeliver() {
        DeliveryStop stop = stops.get(currentStopIndex);
        if (phaseTick == 1 && !stopDelivered) {
            stopDelivered = true;
            Location focus = stop.resolveFocus();
            if (santa != null && santa.isValid() && focus != null) {
                Location sl = santa.getLocation();
                float yaw = lookYaw(sl.getX(), sl.getZ(), focus.getX(), focus.getZ());
                santa.teleport(new Location(world, sl.getX(), sl.getY(), sl.getZ(), yaw, 0.0f));
            }
            if (stop.onDeliver != null) {
                stop.onDeliver.run();
            }
        }
        if (phaseTick % 10 == 0 && santa != null && santa.isValid()) {
            Location sl = santa.getLocation();
            world.spawnParticle(Particle.SNOWFLAKE, sl.getX(), sl.getY() + 1.4, sl.getZ(), 6, 0.4, 0.4, 0.4, 0.02);
        }

        if (phaseTick >= 55) {
            // Check if there is another stop in this batch!
            int nextIdx = currentStopIndex + 1;
            if (nextIdx < stops.size()) {
                Location nextFocus = stops.get(nextIdx).resolveFocus();
                if (nextFocus != null && nextFocus.getWorld() == world) {
                    double distFromSleigh = nextFocus.distance(landLoc);
                    if (distFromSleigh <= WALK_MAX_DIST) {
                        // Close enough — walk directly on foot to the next recipient!
                        currentStopIndex = nextIdx;
                        walkStart = (santa != null && santa.isValid()) ? santa.getLocation() : walkEnd.clone();
                        walkEnd = computeStandSpot(nextFocus, walkStart);
                        stopDelivered = false;
                        phase = PHASE_WALK_TO;
                        phaseTick = 0;
                        return;
                    }
                }
            }
            // Otherwise walk back to the sleigh (either to hop to a farther stop or to take off!)
            walkStart = (santa != null && santa.isValid()) ? santa.getLocation() : walkEnd.clone();
            walkEnd = santaSeatLoc.clone();
            phase = PHASE_WALK_BACK;
            phaseTick = 0;
        }
    }

    private void tickWalkBack() {
        double t = Math.min(1.0, phaseTick / 45.0);
        double ease = smoothStep(t);
        double x = lerp(walkStart.getX(), walkEnd.getX(), ease);
        double z = lerp(walkStart.getZ(), walkEnd.getZ(), ease);
        double groundY = sampleWalkY(x, z, lerp(walkStart.getY(), walkEnd.getY(), ease));
        double bob = Math.abs(Math.sin(phaseTick * 0.45)) * 0.11;
        float yaw = lookYaw(x, z, walkEnd.getX(), walkEnd.getZ());

        if (santa != null && santa.isValid()) {
            santa.teleport(new Location(world, x, groundY + bob, z, yaw, 0.0f));
        }
        if (phaseTick % 6 == 0) {
            world.spawnParticle(Particle.SNOWFLAKE, x, groundY + 0.15, z, 3, 0.18, 0.08, 0.18, 0.01);
        }

        if (phaseTick >= 45) {
            mountSantaInSleigh(new Location(world, landLoc.getX(), landLoc.getY(), landLoc.getZ(), flightYaw, 0.0f));
            int nextIdx = currentStopIndex + 1;
            if (nextIdx < stops.size()) {
                Location nextFocus = stops.get(nextIdx).resolveFocus();
                if (nextFocus != null && nextFocus.getWorld() == world) {
                    // Fly the sleigh over to the next player's spot!
                    currentStopIndex = nextIdx;
                    this.flightStart = landLoc.clone();
                    this.landLoc = findSafeLandingSpot(nextFocus);
                    this.flightEnd = landLoc.clone();
                    this.flightYaw = lookYaw(flightStart.getX(), flightStart.getZ(), flightEnd.getX(), flightEnd.getZ());
                    world.playSound(flightStart, Sound.BLOCK_NOTE_BLOCK_CHIME, 1.1f, 1.3f);
                    this.phase = PHASE_HOP_SLEIGH;
                    this.phaseTick = 0;
                    return;
                }
            }
            // All stops delivered — say goodbye and take off!
            notifyStopPlayers(WinterMessages.santaGoodbye(santaManager.getConfig()));
            world.playSound(landLoc, Sound.BLOCK_NOTE_BLOCK_CHIME, 1.2f, 1.35f);
            double yawRad = Math.toRadians(flightYaw);
            double dirX = -Math.sin(yawRad);
            double dirZ = Math.cos(yawRad);
            this.flightStart = landLoc.clone();
            this.flightEnd = new Location(
                world,
                landLoc.getX() + dirX * 28.0,
                landLoc.getY() + 22.0,
                landLoc.getZ() + dirZ * 28.0,
                flightYaw,
                -22.0f
            );
            this.phase = PHASE_TAKEOFF;
            this.phaseTick = 0;
        }
    }

    private void tickHopSleigh() {
        double t = Math.min(1.0, phaseTick / 65.0);
        double ease = smoothStep(t);
        double x = lerp(flightStart.getX(), flightEnd.getX(), ease);
        double z = lerp(flightStart.getZ(), flightEnd.getZ(), ease);
        double arcHeight = Math.sin(t * Math.PI) * 11.0;
        double y = lerp(flightStart.getY(), flightEnd.getY(), ease) + arcHeight;
        float pitch = (float) (-Math.cos(t * Math.PI) * 18.0);

        Location cur = new Location(world, x, y, z, flightYaw, pitch);
        moveSleigh(cur, true);

        if (phaseTick % 2 == 0) {
            spawnSleighTrail(cur);
        }
        if (phaseTick == 15 || phaseTick == 45) {
            world.playSound(cur, Sound.BLOCK_NOTE_BLOCK_CHIME, 1.0f, 1.25f);
        }

        if (phaseTick >= 65) {
            parkSleighAndWalkToCurrentStop();
        }
    }

    private void tickTakeoff() {
        double t = Math.min(1.0, phaseTick / 70.0);
        double ease = t * t * t;
        double x = lerp(flightStart.getX(), flightEnd.getX(), ease);
        double y = lerp(flightStart.getY(), flightEnd.getY(), ease);
        double z = lerp(flightStart.getZ(), flightEnd.getZ(), ease);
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
            double hx = center.getX() + fx * 3.25 + rx * side;
            double hy = center.getY() + 0.15 + liftY;
            double hz = center.getZ() + fz * 3.25 + rz * side;
            h.teleport(new Location(world, hx, hy, hz, center.getYaw(), center.getPitch()));
        }

        if (includeSanta && santa != null && santa.isValid()) {
            Location seatPos = computeSeatWorldLoc(center);
            if (seatMount != null && seatMount.isValid()) {
                santaManager.teleportRetainingPassengers(seatMount, seatPos);
                if (!seatMount.getPassengers().contains(santa)) {
                    seatMount.addPassenger(santa);
                }
            } else {
                santa.teleport(seatPos);
            }
        }
    }

    private BlockDisplay spawnSeatMount(Location center) {
        Location seatPos = computeSeatWorldLoc(center);
        Entity ent = world.spawnEntity(seatPos, EntityType.BLOCK_DISPLAY);
        if (!(ent instanceof BlockDisplay bd)) {
            if (ent != null) {
                ent.remove();
            }
            return null;
        }
        bd.addScoreboardTag(SantaManager.SANTA_TAG);
        bd.setBlock(Material.AIR.createBlockData());
        bd.setTeleportDuration(2);
        allEntities.add(bd);
        return bd;
    }

    private Location computeSeatWorldLoc(Location center) {
        double yawRad = Math.toRadians(center.getYaw());
        double fx = -Math.sin(yawRad);
        double fz = Math.cos(yawRad);
        return new Location(
            world,
            center.getX() + fx * 0.14,
            center.getY() + 0.72,
            center.getZ() + fz * 0.14,
            center.getYaw(),
            0.0f
        );
    }

    private void mountSantaInSleigh(Location sleighCenter) {
        if (santa == null || !santa.isValid() || seatMount == null || !seatMount.isValid()) {
            return;
        }
        Location seatPos = computeSeatWorldLoc(sleighCenter);
        santaManager.teleportRetainingPassengers(seatMount, seatPos);
        if (!seatMount.getPassengers().contains(santa)) {
            santa.teleport(seatPos);
            seatMount.addPassenger(santa);
        }
    }

    private void dismountSanta() {
        if (seatMount != null && seatMount.isValid()) {
            seatMount.eject();
        }
        if (santa != null && santa.isValid()) {
            santa.leaveVehicle();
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

        // Harness shafts & golden reins connecting the sleigh front to the two reindeer
        addPart(origin, Material.DARK_OAK_PLANKS, -0.78f, 0.88f, 2.15f, 0.07f, 0.07f, 2.10f);
        addPart(origin, Material.DARK_OAK_PLANKS,  0.78f, 0.88f, 2.15f, 0.07f, 0.07f, 2.10f);
        addPart(origin, Material.GOLD_BLOCK,       0.00f, 0.88f, 2.35f, 1.66f, 0.07f, 0.08f);
        addPart(origin, Material.GOLD_BLOCK,      -0.78f, 1.18f, 2.15f, 0.04f, 0.04f, 2.05f);
        addPart(origin, Material.GOLD_BLOCK,       0.78f, 1.18f, 2.15f, 0.04f, 0.04f, 2.05f);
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

    private void notifyStopPlayers(String message) {
        List<Player> seen = new ArrayList<>();
        for (DeliveryStop s : stops) {
            if (s.player != null && s.player.isOnline() && !seen.contains(s.player)) {
                seen.add(s.player);
                s.player.sendMessage(message);
            }
        }
    }

    private Location findSafeLandingSpot(Location focus) {
        World w = focus.getWorld();
        int focusY = focus.getBlockY();
        Location bestLoc = null;
        int bestScore = Integer.MAX_VALUE;
        double baseAngle = ThreadLocalRandom.current().nextDouble(0.0, Math.PI * 2.0);

        double[] radii = {7.0, 9.0, 11.0, 5.5};
        for (double r : radii) {
            for (int i = 0; i < 16; i++) {
                double ang = baseAngle + (i * Math.PI / 8.0);
                int lx = focus.getBlockX() + (int) Math.round(Math.cos(ang) * r);
                int lz = focus.getBlockZ() + (int) Math.round(Math.sin(ang) * r);
                if (!w.isChunkLoaded(lx >> 4, lz >> 4)) {
                    continue;
                }
                int gy = findGroundYNear(w, lx, lz, focusY, 4);
                if (gy == Integer.MIN_VALUE) {
                    continue;
                }
                int score = scoreLandingPad(w, lx, gy, lz, focusY);
                if (score < bestScore) {
                    bestScore = score;
                    bestLoc = new Location(w, lx + 0.5, gy, lz + 0.5);
                    if (bestScore == 0) {
                        return bestLoc;
                    }
                }
            }
        }
        if (bestLoc != null) {
            return bestLoc;
        }
        int fx = focus.getBlockX() + 7;
        int fz = focus.getBlockZ();
        int gy = findGroundYNear(w, fx, fz, focusY, 6);
        return new Location(w, fx + 0.5, gy != Integer.MIN_VALUE ? gy : focus.getY(), fz + 0.5);
    }

    private int scoreLandingPad(World w, int cx, int gy, int cz, int focusY) {
        int penalty = Math.abs(gy - focusY) * 6;
        // Check 5x5 footprint from gy to gy+4 for obstacles (cabins, trees, lanterns, fences)
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = -2; dz <= 2; dz++) {
                int bx = cx + dx;
                int bz = cz + dz;
                Material floorMat = w.getBlockAt(bx, gy - 1, bz).getType();
                if (!isSolidGround(floorMat)) {
                    penalty += 25;
                }
                if (isBuildingOrTree(floorMat)) {
                    penalty += 60;
                }
                for (int dy = 0; dy <= 4; dy++) {
                    Material m = w.getBlockAt(bx, gy + dy, bz).getType();
                    if (!isPassable(m)) {
                        penalty += (dy <= 2) ? 80 : 40;
                    }
                }
                // Check open sky directly above landing pad (dy=5..12)
                for (int dy = 5; dy <= 12; dy += 2) {
                    Material m = w.getBlockAt(bx, gy + dy, bz).getType();
                    if (!isPassable(m)) {
                        penalty += 20;
                    }
                }
            }
        }
        return penalty;
    }

    private double[] chooseClearFlightDir(Location land, Location focus) {
        double dx = focus.getX() - land.getX();
        double dz = focus.getZ() - land.getZ();
        double len = Math.hypot(dx, dz);
        double tx = (len > 0.1) ? (-dz / len) : 1.0;
        double tz = (len > 0.1) ? (dx / len) : 0.0;
        double[][] candidates = {
            {tx, tz}, {-tx, -tz},
            {len > 0.1 ? dx / len : 0.0, len > 0.1 ? dz / len : 1.0},
            {len > 0.1 ? -dx / len : 0.0, len > 0.1 ? -dz / len : -1.0}
        };
        double[] best = candidates[0];
        int bestBlocked = Integer.MAX_VALUE;
        for (double[] c : candidates) {
            int blocked = 0;
            for (int dist = 3; dist <= 18; dist += 3) {
                double frac = dist / 26.0;
                int yOff = (int) Math.round(frac * 14.0);
                // Check both approach (-c) and takeoff (+c) corridors
                for (int sign : new int[]{-1, 1}) {
                    int bx = (int) Math.floor(land.getX() + sign * c[0] * dist);
                    int bz = (int) Math.floor(land.getZ() + sign * c[1] * dist);
                    int by = land.getBlockY() + yOff + 1;
                    if (world.isChunkLoaded(bx >> 4, bz >> 4)) {
                        if (!isPassable(world.getBlockAt(bx, by, bz).getType())) {
                            blocked += 2;
                        }
                        if (!isPassable(world.getBlockAt(bx, by + 1, bz).getType())) {
                            blocked += 1;
                        }
                    }
                }
            }
            if (blocked < bestBlocked) {
                bestBlocked = blocked;
                best = c;
            }
        }
        return best;
    }

    private Location computeStandSpot(Location focus, Location fromLoc) {
        double dx = fromLoc.getX() - focus.getX();
        double dz = fromLoc.getZ() - focus.getZ();
        double baseAng = Math.atan2(dz, dx);
        double[] offsets = {0.0, 0.5, -0.5, 1.0, -1.0, 1.6, -1.6, Math.PI};
        for (double off : offsets) {
            double ang = baseAng + off;
            double sx = focus.getX() + Math.cos(ang) * 2.1;
            double sz = focus.getZ() + Math.sin(ang) * 2.1;
            int bx = (int) Math.floor(sx);
            int bz = (int) Math.floor(sz);
            int gy = findGroundYNear(world, bx, bz, focus.getBlockY(), 2);
            if (gy != Integer.MIN_VALUE) {
                return new Location(world, sx, gy, sz);
            }
        }
        double dist = Math.hypot(dx, dz);
        double ox = (dist > 0.1) ? (dx / dist) * 2.1 : 2.1;
        double oz = (dist > 0.1) ? (dz / dist) * 2.1 : 0.0;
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
        int gy = findGroundYNear(world, bx, bz, (int) Math.floor(fallbackY), 2);
        if (gy != Integer.MIN_VALUE) {
            return gy;
        }
        return fallbackY;
    }

    private static int findGroundYNear(World w, int bx, int bz, int refY, int maxDelta) {
        // Scan outward from refY (0, -1, +1, -2, +2...) so Santa stays under tree canopies & roofs!
        for (int d = 0; d <= maxDelta; d++) {
            int[] ys = (d == 0) ? new int[]{refY} : new int[]{refY - d, refY + d};
            for (int y : ys) {
                if (y <= w.getMinHeight() + 1 || y >= w.getMaxHeight() - 3) {
                    continue;
                }
                Material below = w.getBlockAt(bx, y - 1, bz).getType();
                Material feet = w.getBlockAt(bx, y, bz).getType();
                Material head = w.getBlockAt(bx, y + 1, bz).getType();
                if (isSolidGround(below) && isPassable(feet) && isPassable(head)) {
                    return y;
                }
            }
        }
        return Integer.MIN_VALUE;
    }

    private static boolean isPassable(Material m) {
        if (m == null) {
            return true;
        }
        if (m == Material.AIR || m == Material.CAVE_AIR || m == Material.VOID_AIR || m == Material.SNOW) {
            return true;
        }
        return !m.isSolid();
    }

    private static boolean isSolidGround(Material m) {
        if (m == null || !m.isSolid()) {
            return false;
        }
        String n = m.name();
        if (n.endsWith("_LEAVES") || n.contains("FENCE") || n.contains("WALL") || n.contains("LANTERN")) {
            return false;
        }
        return m != Material.SNOW && m != Material.POWDER_SNOW;
    }

    private static boolean isBuildingOrTree(Material m) {
        if (m == null) {
            return false;
        }
        String n = m.name();
        return n.endsWith("_LEAVES") || n.endsWith("_LOG") || n.endsWith("_PLANKS")
            || n.endsWith("_STAIRS") || n.endsWith("_SLAB") || n.contains("SHULKER")
            || n.contains("CHEST") || n.contains("BARREL") || n.contains("CAMPFIRE");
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
