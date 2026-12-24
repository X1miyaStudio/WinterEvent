import os
import shutil
import subprocess
import zipfile

ROOT = os.path.dirname(os.path.abspath(__file__))
BUILD = os.path.join(ROOT, ".build")
STUBS = os.path.join(BUILD, "stubs")
STUB_OUT = os.path.join(BUILD, "stub_out")
OUT = os.path.join(BUILD, "out")
RELEASES = os.path.join(ROOT, "RELEASES")

for d in (STUBS, STUB_OUT, OUT, RELEASES):
    os.makedirs(d, exist_ok=True)

stub_files = {
    "org/bukkit/plugin/Plugin.java": "package org.bukkit.plugin; public interface Plugin {}",
    "org/bukkit/NamespacedKey.java": """package org.bukkit;
public final class NamespacedKey {
    public static NamespacedKey minecraft(String key) { return null; }
    public String getKey() { return null; }
}""",
    "org/bukkit/Keyed.java": """package org.bukkit;
public interface Keyed {
    NamespacedKey getKey();
}""",
    "org/bukkit/block/Biome.java": """package org.bukkit.block;
import org.bukkit.Keyed;
public interface Biome extends Keyed {
    Biome SNOWY_TAIGA = null;
    Biome SNOWY_PLAINS = null;
}""",
    "org/bukkit/Registry.java": """package org.bukkit;
import org.bukkit.block.Biome;
public interface Registry<T extends Keyed> {
    Registry<Biome> BIOME = null;
    T get(NamespacedKey key);
}""",
    "org/bukkit/configuration/file/FileConfiguration.java": """package org.bukkit.configuration.file;
import java.util.List;
public class FileConfiguration {
    public boolean getBoolean(String path, boolean def) { return def; }
    public int getInt(String path, int def) { return def; }
    public double getDouble(String path, double def) { return def; }
    public String getString(String path, String def) { return def; }
    public List<String> getStringList(String path) { return null; }
    public void set(String path, Object value) {}
}""",
    "org/bukkit/command/CommandSender.java": """package org.bukkit.command;
public interface CommandSender {
    void sendMessage(String message);
    boolean isOp();
    boolean hasPermission(String permission);
}""",
    "org/bukkit/command/Command.java": "package org.bukkit.command; public class Command { public String getName() { return null; } }",
    "org/bukkit/command/CommandExecutor.java": """package org.bukkit.command;
public interface CommandExecutor {
    boolean onCommand(CommandSender sender, Command command, String label, String[] args);
}""",
    "org/bukkit/command/TabCompleter.java": """package org.bukkit.command;
import java.util.List;
public interface TabCompleter {
    List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args);
}""",
    "org/bukkit/command/PluginCommand.java": """package org.bukkit.command;
public class PluginCommand extends Command {
    public void setExecutor(CommandExecutor executor) {}
    public void setTabCompleter(TabCompleter completer) {}
}""",
    "org/bukkit/event/Listener.java": "package org.bukkit.event; public interface Listener {}",
    "org/bukkit/event/EventPriority.java": "package org.bukkit.event; public enum EventPriority { LOWEST, LOW, NORMAL, HIGH, HIGHEST, MONITOR }",
    "org/bukkit/event/EventHandler.java": """package org.bukkit.event;
import java.lang.annotation.*;
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface EventHandler {
    EventPriority priority() default EventPriority.NORMAL;
    boolean ignoreCancelled() default false;
}""",
    "org/bukkit/event/weather/WeatherChangeEvent.java": """package org.bukkit.event.weather;
import org.bukkit.World;
public class WeatherChangeEvent {
    public World getWorld() { return null; }
    public boolean toWeatherState() { return false; }
    public void setCancelled(boolean cancel) {}
}""",
    "org/bukkit/event/world/ChunkLoadEvent.java": """package org.bukkit.event.world;
import org.bukkit.Chunk;
import org.bukkit.World;
public class ChunkLoadEvent {
    public Chunk getChunk() { return null; }
    public World getWorld() { return null; }
}""",
    "org/bukkit/event/entity/EntityDamageByEntityEvent.java": """package org.bukkit.event.entity;
import org.bukkit.entity.Entity;
public class EntityDamageByEntityEvent {
    public Entity getDamager() { return null; }
    public Entity getEntity() { return null; }
    public void setDamage(double damage) {}
    public double getDamage() { return 0; }
}""",
    "org/bukkit/event/entity/ProjectileHitEvent.java": """package org.bukkit.event.entity;
import org.bukkit.block.Block;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Projectile;
public class ProjectileHitEvent {
    public Projectile getEntity() { return null; }
    public Entity getHitEntity() { return null; }
    public Block getHitBlock() { return null; }
    public BlockFace getHitBlockFace() { return null; }
}""",
    "org/bukkit/Color.java": """package org.bukkit;
public final class Color {
    public static final Color RED = null;
    public static final Color WHITE = null;
}""",
    "org/bukkit/Sound.java": """package org.bukkit;
public enum Sound { BLOCK_NOTE_BLOCK_CHIME, ITEM_ELYTRA_FLYING, BLOCK_FIRE_EXTINGUISH }""",
    "org/bukkit/event/inventory/InventoryCloseEvent.java": """package org.bukkit.event.inventory;
import org.bukkit.entity.HumanEntity;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryView;
public class InventoryCloseEvent {
    public HumanEntity getPlayer() { return null; }
    public Inventory getInventory() { return null; }
    public InventoryView getView() { return null; }
}""",
    "org/joml/Vector3f.java": """package org.joml;
public class Vector3f {
    public Vector3f(float x, float y, float z) {}
}""",
    "org/joml/AxisAngle4f.java": """package org.joml;
public class AxisAngle4f {
    public AxisAngle4f(float angle, float x, float y, float z) {}
}""",
    "org/bukkit/util/Transformation.java": """package org.bukkit.util;
import org.joml.AxisAngle4f;
import org.joml.Vector3f;
public class Transformation {
    public Transformation(Vector3f translation, AxisAngle4f leftRotation, Vector3f scale, AxisAngle4f rightRotation) {}
}""",
    "org/bukkit/Material.java": """package org.bukkit;
import org.bukkit.block.data.BlockData;
public enum Material {
    AIR, CAVE_AIR, VOID_AIR, SNOW, SNOW_BLOCK, POWDER_SNOW, WATER, LAVA, ICE, PACKED_ICE, BLUE_ICE,
    WRITTEN_BOOK, WRITABLE_BOOK, COOKIE, SNOWBALL, IRON_INGOT, FIREWORK_ROCKET, SWEET_BERRIES, DIAMOND,
    LEATHER_HELMET, LEATHER_CHESTPLATE, LEATHER_LEGGINGS, LEATHER_BOOTS,
    GOLD_BLOCK, DARK_OAK_PLANKS, RED_CONCRETE, SPRUCE_PLANKS, LIME_WOOL, LIGHT_BLUE_WOOL, LANTERN,
    FIRE, SOUL_FIRE;
    public boolean isOccluding() { return false; }
    public boolean isSolid() { return false; }
    public boolean isItem() { return true; }
    public int getMaxStackSize() { return 64; }
    public BlockData createBlockData() { return null; }
    public static Material matchMaterial(String name) { return null; }
}""",
    "org/bukkit/GameMode.java": "package org.bukkit; public enum GameMode { SURVIVAL, CREATIVE, ADVENTURE, SPECTATOR }",
    "org/bukkit/util/Vector.java": """package org.bukkit.util;
public class Vector {
    public double getX() { return 0; }
    public double getY() { return 0; }
    public double getZ() { return 0; }
    public Vector setX(double x) { return this; }
    public Vector setY(double y) { return this; }
    public Vector setZ(double z) { return this; }
    public Vector multiply(double m) { return this; }
}""",
    "org/bukkit/inventory/meta/ItemMeta.java": """package org.bukkit.inventory.meta;
public interface ItemMeta {
    String getDisplayName();
}""",
    "org/bukkit/inventory/meta/BookMeta.java": """package org.bukkit.inventory.meta;
import java.util.List;
public interface BookMeta extends ItemMeta {
    String getTitle();
    List<String> getPages();
}""",
    "org/bukkit/inventory/meta/LeatherArmorMeta.java": """package org.bukkit.inventory.meta;
import org.bukkit.Color;
public interface LeatherArmorMeta extends ItemMeta {
    void setColor(Color color);
}""",
    "org/bukkit/inventory/ItemStack.java": """package org.bukkit.inventory;
import org.bukkit.Material;
import org.bukkit.inventory.meta.ItemMeta;
public class ItemStack {
    public ItemStack(Material type, int amount) {}
    public Material getType() { return null; }
    public int getAmount() { return 1; }
    public void setAmount(int amount) {}
    public ItemMeta getItemMeta() { return null; }
    public boolean setItemMeta(ItemMeta meta) { return true; }
}""",
    "org/bukkit/inventory/InventoryHolder.java": "package org.bukkit.inventory; public interface InventoryHolder {}",
    "org/bukkit/inventory/Inventory.java": """package org.bukkit.inventory;
import java.util.HashMap;
public interface Inventory {
    int getSize();
    ItemStack getItem(int index);
    void setItem(int index, ItemStack item);
    HashMap<Integer, ItemStack> addItem(ItemStack... items);
    InventoryHolder getHolder();
}""",
    "org/bukkit/inventory/InventoryView.java": """package org.bukkit.inventory;
public interface InventoryView {
    String getTitle();
}""",
    "org/bukkit/inventory/EntityEquipment.java": """package org.bukkit.inventory;
public interface EntityEquipment {
    void setHelmet(ItemStack item);
    void setChestplate(ItemStack item);
    void setLeggings(ItemStack item);
    void setBoots(ItemStack item);
}""",
    "org/bukkit/inventory/PlayerInventory.java": """package org.bukkit.inventory;
public interface PlayerInventory extends Inventory {
    ItemStack[] getArmorContents();
    ItemStack getItemInMainHand();
}""",
    "org/bukkit/block/BlockState.java": """package org.bukkit.block;
import org.bukkit.Location;
public interface BlockState {
    Location getLocation();
}""",
    "org/bukkit/block/Container.java": """package org.bukkit.block;
import org.bukkit.inventory.InventoryHolder;
public interface Container extends BlockState, InventoryHolder {}""",
    "org/bukkit/block/DoubleChest.java": """package org.bukkit.block;
import org.bukkit.Location;
import org.bukkit.inventory.InventoryHolder;
public class DoubleChest implements InventoryHolder {
    public Location getLocation() { return null; }
}""",
    "org/bukkit/Particle.java": """package org.bukkit;
public enum Particle { SNOWFLAKE, CLOUD, WHITE_SMOKE, END_ROD }""",
    "org/bukkit/Location.java": """package org.bukkit;
import org.bukkit.util.Vector;
public class Location implements Cloneable {
    public Location(World w, double x, double y, double z) {}
    public Location(World w, double x, double y, double z, float yaw, float pitch) {}
    public World getWorld() { return null; }
    public double getX() { return 0; }
    public double getY() { return 0; }
    public double getZ() { return 0; }
    public void setY(double y) {}
    public float getYaw() { return 0; }
    public float getPitch() { return 0; }
    public void setYaw(float yaw) {}
    public void setPitch(float pitch) {}
    public int getBlockX() { return 0; }
    public int getBlockY() { return 0; }
    public int getBlockZ() { return 0; }
    public Vector getDirection() { return null; }
    public Location add(double x, double y, double z) { return this; }
    public Location add(Vector v) { return this; }
    public double distance(Location o) { return 0; }
    public double distanceSquared(Location o) { return 0; }
    @Override public Location clone() { return this; }
}""",
    "org/bukkit/block/data/BlockData.java": "package org.bukkit.block.data; public interface BlockData {}",
    "org/bukkit/block/data/Levelled.java": """package org.bukkit.block.data;
public interface Levelled extends BlockData {
    int getLevel();
}""",
    "org/bukkit/block/data/Snowable.java": """package org.bukkit.block.data;
public interface Snowable extends BlockData {
    boolean isSnowy();
    void setSnowy(boolean snowy);
}""",
    "org/bukkit/block/data/type/Snow.java": """package org.bukkit.block.data.type;
import org.bukkit.block.data.BlockData;
public interface Snow extends BlockData {
    int getLayers();
    void setLayers(int layers);
    int getMaximumLayers();
}""",
    "org/bukkit/block/BlockFace.java": """package org.bukkit.block;
public enum BlockFace { UP, DOWN, NORTH, SOUTH, EAST, WEST }""",
    "org/bukkit/block/Block.java": """package org.bukkit.block;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.data.BlockData;
public interface Block {
    Material getType();
    void setType(Material type);
    void setType(Material type, boolean applyPhysics);
    BlockData getBlockData();
    void setBlockData(BlockData data, boolean applyPhysics);
    byte getLightFromBlocks();
    Block getRelative(BlockFace face);
    Location getLocation();
    World getWorld();
}""",
    "org/bukkit/Chunk.java": """package org.bukkit;
public interface Chunk {
    int getX();
    int getZ();
    World getWorld();
}""",
    "org/bukkit/entity/EntityType.java": """package org.bukkit.entity;
public enum EntityType { SNOW_GOLEM, ZOMBIE, BLOCK_DISPLAY, HORSE }""",
    "org/bukkit/entity/Entity.java": """package org.bukkit.entity;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.bukkit.Location;
import org.bukkit.World;
public interface Entity {
    UUID getUniqueId();
    Location getLocation();
    World getWorld();
    EntityType getType();
    boolean addScoreboardTag(String tag);
    Set<String> getScoreboardTags();
    List<Entity> getNearbyEntities(double x, double y, double z);
    void setCustomName(String name);
    void setCustomNameVisible(boolean flag);
    void setInvulnerable(boolean flag);
    void setSilent(boolean flag);
    void setGravity(boolean gravity);
    int getFireTicks();
    void setFireTicks(int ticks);
    org.bukkit.util.Vector getVelocity();
    void setVelocity(org.bukkit.util.Vector velocity);
    boolean teleport(Location loc);
    List<Entity> getPassengers();
    boolean addPassenger(Entity passenger);
    boolean eject();
    boolean leaveVehicle();
    boolean isDead();
    boolean isValid();
    void remove();
}""",
    "org/bukkit/entity/Display.java": """package org.bukkit.entity;
import org.bukkit.util.Transformation;
public interface Display extends Entity {
    void setTransformation(Transformation transformation);
    void setTeleportDuration(int duration);
}""",
    "org/bukkit/entity/BlockDisplay.java": """package org.bukkit.entity;
import org.bukkit.block.data.BlockData;
public interface BlockDisplay extends Display {
    void setBlock(BlockData block);
}""",
    "org/bukkit/entity/Horse.java": """package org.bukkit.entity;
public interface Horse extends LivingEntity {
    enum Color { WHITE, CREAMY, CHESTNUT, BROWN, BLACK, GRAY, DARK_BROWN }
    void setAdult();
    void setColor(Color color);
}""",
    "org/bukkit/projectiles/ProjectileSource.java": "package org.bukkit.projectiles; public interface ProjectileSource {}",
    "org/bukkit/entity/Projectile.java": """package org.bukkit.entity;
import org.bukkit.projectiles.ProjectileSource;
public interface Projectile extends Entity {
    ProjectileSource getShooter();
}""",
    "org/bukkit/entity/Snowball.java": "package org.bukkit.entity; public interface Snowball extends Projectile {}",
    "org/bukkit/potion/PotionEffectType.java": """package org.bukkit.potion;
public class PotionEffectType {
    public static final PotionEffectType SLOWNESS = null;
}""",
    "org/bukkit/potion/PotionEffect.java": """package org.bukkit.potion;
public class PotionEffect {
    public PotionEffect(PotionEffectType type, int duration, int amplifier, boolean ambient, boolean particles, boolean icon) {}
}""",
    "org/bukkit/entity/LivingEntity.java": """package org.bukkit.entity;
import org.bukkit.inventory.EntityEquipment;
public interface LivingEntity extends Entity {
    boolean addPotionEffect(org.bukkit.potion.PotionEffect effect);
    void setAI(boolean ai);
    void setRemoveWhenFarAway(boolean remove);
    EntityEquipment getEquipment();
}""",
    "org/bukkit/entity/Zombie.java": """package org.bukkit.entity;
public interface Zombie extends LivingEntity {
    void setAdult();
}""",
    "org/bukkit/entity/HumanEntity.java": """package org.bukkit.entity;
public interface HumanEntity extends LivingEntity {}""",
    "org/bukkit/entity/Player.java": """package org.bukkit.entity;
import java.util.UUID;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.command.CommandSender;
import org.bukkit.inventory.PlayerInventory;
public interface Player extends HumanEntity, CommandSender {
    String getName();
    UUID getUniqueId();
    boolean isOnline();
    GameMode getGameMode();
    Location getEyeLocation();
    PlayerInventory getInventory();
    int getFreezeTicks();
    void setFreezeTicks(int ticks);
    boolean isSneaking();
    void playSound(Location loc, org.bukkit.Sound sound, float volume, float pitch);
    void spawnParticle(org.bukkit.Particle p, double x, double y, double z, int count, double ox, double oy, double oz, double extra);
}""",
    "org/bukkit/HeightMap.java": "package org.bukkit; public enum HeightMap { MOTION_BLOCKING, MOTION_BLOCKING_NO_LEAVES, OCEAN_FLOOR, OCEAN_FLOOR_WG, WORLD_SURFACE, WORLD_SURFACE_WG }",
    "org/bukkit/World.java": """package org.bukkit;
import java.util.Collection;
import java.util.List;
import org.bukkit.block.Biome;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
public interface World {
    enum Environment { NORMAL, NETHER, THE_END }
    String getName();
    Environment getEnvironment();
    int getMinHeight();
    int getMaxHeight();
    long getTime();
    boolean hasStorm();
    void setStorm(boolean hasStorm);
    void setWeatherDuration(int duration);
    int getHighestBlockYAt(int x, int z);
    int getHighestBlockYAt(int x, int z, HeightMap heightMap);
    Block getBlockAt(int x, int y, int z);
    Biome getBiome(int x, int y, int z);
    void setBiome(int x, int y, int z, Biome biome);
    boolean isChunkLoaded(int x, int z);
    Chunk[] getLoadedChunks();
    Entity spawnEntity(Location loc, EntityType type);
    List<Player> getPlayers();
    List<Entity> getEntities();
    void spawnParticle(Particle p, double x, double y, double z, int count, double ox, double oy, double oz, double extra);
    void playSound(Location loc, Sound sound, float volume, float pitch);
    void dropItemNaturally(Location loc, org.bukkit.inventory.ItemStack item);
}""",
    "org/bukkit/scheduler/BukkitTask.java": "package org.bukkit.scheduler; public interface BukkitTask { void cancel(); }",
    "org/bukkit/scheduler/BukkitScheduler.java": """package org.bukkit.scheduler;
import org.bukkit.plugin.Plugin;
public interface BukkitScheduler {
    BukkitTask runTaskTimer(Plugin plugin, Runnable task, long delay, long period);
    BukkitTask runTaskLater(Plugin plugin, Runnable task, long delay);
    BukkitTask runTaskAsynchronously(Plugin plugin, Runnable task);
    BukkitTask runTask(Plugin plugin, Runnable task);
}""",
    "org/bukkit/plugin/PluginManager.java": """package org.bukkit.plugin;
import org.bukkit.event.Listener;
public interface PluginManager {
    void registerEvents(Listener listener, Plugin plugin);
}""",
    "org/bukkit/Server.java": """package org.bukkit;
import java.util.Collection;
import java.util.List;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.plugin.PluginManager;
import org.bukkit.scheduler.BukkitScheduler;
public interface Server {
    PluginManager getPluginManager();
    BukkitScheduler getScheduler();
    Collection<? extends Player> getOnlinePlayers();
    Player getPlayerExact(String name);
    List<World> getWorlds();
    CommandSender getConsoleSender();
    boolean dispatchCommand(CommandSender sender, String commandLine);
}""",
    "org/bukkit/plugin/java/JavaPlugin.java": """package org.bukkit.plugin.java;
import java.io.File;
import java.util.logging.Logger;
import org.bukkit.Server;
import org.bukkit.command.PluginCommand;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.plugin.Plugin;
public abstract class JavaPlugin implements Plugin {
    public void onEnable() {}
    public void onDisable() {}
    public void saveDefaultConfig() {}
    public void reloadConfig() {}
    public void saveConfig() {}
    public File getDataFolder() { return null; }
    public FileConfiguration getConfig() { return null; }
    public Server getServer() { return null; }
    public Logger getLogger() { return null; }
    public PluginCommand getCommand(String name) { return null; }
}""",
}

stub_paths = []
for rel, code in stub_files.items():
    p = os.path.join(STUBS, rel.replace("/", os.sep))
    os.makedirs(os.path.dirname(p), exist_ok=True)
    with open(p, "w", encoding="utf-8") as f:
        f.write(code)
    stub_paths.append(p)

src_root = os.path.join(ROOT, "src", "main", "java")
src_files = []
for root, _, files in os.walk(src_root):
    for fn in sorted(files):
        if fn.endswith(".java"):
            src_files.append(os.path.join(root, fn))

res_dir = os.path.join(ROOT, "src", "main", "resources")

subprocess.run(["javac", "--release", "21", "-d", STUB_OUT] + stub_paths, check=True)
subprocess.run(
    ["javac", "--release", "21", "-Xlint:all", "-Werror", "-cp", STUB_OUT, "-d", OUT] + src_files,
    check=True,
)

jar_path = os.path.join(RELEASES, "WinterEvent-v1.0.0.jar")
with zipfile.ZipFile(jar_path, "w", zipfile.ZIP_DEFLATED) as zf:
    for fn in ("plugin.yml", "config.yml"):
        zf.write(os.path.join(res_dir, fn), fn)
    for root, _, files in os.walk(OUT):
        for fn in sorted(files):
            full = os.path.join(root, fn)
            rel = os.path.relpath(full, OUT).replace("\\", "/")
            zf.write(full, rel)

shutil.rmtree(BUILD, ignore_errors=True)
print(f"Built {jar_path} ({os.path.getsize(jar_path)} bytes)")
