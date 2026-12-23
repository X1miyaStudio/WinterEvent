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
    "org/bukkit/Material.java": """package org.bukkit;
public enum Material {
    AIR, CAVE_AIR, VOID_AIR, SNOW, SNOW_BLOCK, POWDER_SNOW, WATER, LAVA, ICE, PACKED_ICE, BLUE_ICE;
    public boolean isOccluding() { return false; }
    public boolean isSolid() { return false; }
}""",
    "org/bukkit/GameMode.java": "package org.bukkit; public enum GameMode { SURVIVAL, CREATIVE, ADVENTURE, SPECTATOR }",
    "org/bukkit/util/Vector.java": """package org.bukkit.util;
public class Vector {
    public double getX() { return 0; }
    public double getY() { return 0; }
    public double getZ() { return 0; }
}""",
    "org/bukkit/inventory/ItemStack.java": """package org.bukkit.inventory;
import org.bukkit.Material;
public class ItemStack {
    public Material getType() { return null; }
}""",
    "org/bukkit/inventory/PlayerInventory.java": """package org.bukkit.inventory;
public interface PlayerInventory {
    ItemStack[] getArmorContents();
}""",
    "org/bukkit/Particle.java": """package org.bukkit;
public enum Particle { SNOWFLAKE, CLOUD }""",
    "org/bukkit/Location.java": """package org.bukkit;
import org.bukkit.util.Vector;
public class Location {
    public Location(World w, double x, double y, double z) {}
    public World getWorld() { return null; }
    public double getX() { return 0; }
    public double getY() { return 0; }
    public double getZ() { return 0; }
    public int getBlockX() { return 0; }
    public int getBlockY() { return 0; }
    public int getBlockZ() { return 0; }
    public Vector getDirection() { return null; }
}""",
    "org/bukkit/block/data/BlockData.java": "package org.bukkit.block.data; public interface BlockData {}",
    "org/bukkit/block/data/Levelled.java": """package org.bukkit.block.data;
public interface Levelled extends BlockData {
    int getLevel();
}""",
    "org/bukkit/block/data/type/Snow.java": """package org.bukkit.block.data.type;
import org.bukkit.block.data.BlockData;
public interface Snow extends BlockData {
    int getLayers();
    void setLayers(int layers);
    int getMaximumLayers();
}""",
    "org/bukkit/block/Block.java": """package org.bukkit.block;
import org.bukkit.Material;
import org.bukkit.block.data.BlockData;
public interface Block {
    Material getType();
    void setType(Material type);
    void setType(Material type, boolean applyPhysics);
    BlockData getBlockData();
    void setBlockData(BlockData data, boolean applyPhysics);
    byte getLightFromBlocks();
}""",
    "org/bukkit/Chunk.java": """package org.bukkit;
public interface Chunk {
    int getX();
    int getZ();
    World getWorld();
}""",
    "org/bukkit/entity/EntityType.java": """package org.bukkit.entity;
public enum EntityType { SNOW_GOLEM }""",
    "org/bukkit/entity/Entity.java": """package org.bukkit.entity;
import java.util.List;
import java.util.Set;
import org.bukkit.Location;
import org.bukkit.World;
public interface Entity {
    Location getLocation();
    World getWorld();
    EntityType getType();
    boolean addScoreboardTag(String tag);
    Set<String> getScoreboardTags();
    List<Entity> getNearbyEntities(double x, double y, double z);
    void remove();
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
public interface LivingEntity extends Entity {
    boolean addPotionEffect(org.bukkit.potion.PotionEffect effect);
}""",
    "org/bukkit/entity/Player.java": """package org.bukkit.entity;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.inventory.PlayerInventory;
public interface Player extends LivingEntity {
    String getName();
    GameMode getGameMode();
    Location getEyeLocation();
    PlayerInventory getInventory();
    int getFreezeTicks();
    void setFreezeTicks(int ticks);
    void spawnParticle(org.bukkit.Particle p, double x, double y, double z, int count, double ox, double oy, double oz, double extra);
}""",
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
    boolean hasStorm();
    void setStorm(boolean hasStorm);
    void setWeatherDuration(int duration);
    int getHighestBlockYAt(int x, int z);
    Block getBlockAt(int x, int y, int z);
    Biome getBiome(int x, int y, int z);
    void setBiome(int x, int y, int z, Biome biome);
    boolean isChunkLoaded(int x, int z);
    Chunk[] getLoadedChunks();
    Entity spawnEntity(Location loc, EntityType type);
    List<Player> getPlayers();
    List<Entity> getEntities();
    void spawnParticle(Particle p, double x, double y, double z, int count, double ox, double oy, double oz, double extra);
}""",
    "org/bukkit/scheduler/BukkitTask.java": "package org.bukkit.scheduler; public interface BukkitTask { void cancel(); }",
    "org/bukkit/scheduler/BukkitScheduler.java": """package org.bukkit.scheduler;
import org.bukkit.plugin.Plugin;
public interface BukkitScheduler {
    BukkitTask runTaskTimer(Plugin plugin, Runnable task, long delay, long period);
}""",
    "org/bukkit/plugin/PluginManager.java": """package org.bukkit.plugin;
import org.bukkit.event.Listener;
public interface PluginManager {
    void registerEvents(Listener listener, Plugin plugin);
}""",
    "org/bukkit/Server.java": """package org.bukkit;
import java.util.Collection;
import java.util.List;
import org.bukkit.entity.Player;
import org.bukkit.plugin.PluginManager;
import org.bukkit.scheduler.BukkitScheduler;
public interface Server {
    PluginManager getPluginManager();
    BukkitScheduler getScheduler();
    Collection<? extends Player> getOnlinePlayers();
    List<World> getWorlds();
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
