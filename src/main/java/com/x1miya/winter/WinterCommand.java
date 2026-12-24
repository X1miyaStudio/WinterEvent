package com.x1miya.winter;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

import org.bukkit.HeightMap;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;

public final class WinterCommand implements CommandExecutor, TabCompleter {

    private static final List<String> SUBCOMMANDS = Arrays.asList(
        "on", "off", "restore", "thaw", "blizzard", "santa", "wishes", "clean", "reload", "status"
    );

    private final WinterPlugin plugin;
    private final WinterConfig config;
    private final BiomeManager biomeManager;
    private final SantaManager santaManager;
    private final WinterTask winterTask;

    public WinterCommand(
        WinterPlugin plugin,
        WinterConfig config,
        BiomeManager biomeManager,
        SantaManager santaManager,
        WinterTask winterTask
    ) {
        this.plugin = plugin;
        this.config = config;
        this.biomeManager = biomeManager;
        this.santaManager = santaManager;
        this.winterTask = winterTask;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!hasAdminPermission(sender)) {
            return true;
        }
        if (args.length == 0 || args[0].equalsIgnoreCase("status")) {
            sender.sendMessage("[WinterEvent] active=" + config.isEnabled()
                + ", restore=" + config.isRestoreMode()
                + ", biome=" + config.getWinterBiomeKey()
                + ", storm=" + config.isEternalStorm()
                + ", snow=" + config.isAccumulateSnow()
                + ", ice=" + config.isFreezeWater()
                + ", cycle=" + config.isWeatherCycle()
                + ", blizzard=" + winterTask.isBlizzardActive()
                + ", freeze=" + config.isFreezeMechanic()
                + ", snowmen=" + config.isSpawnSnowmen()
                + ", dmg=" + config.getPlayerSnowballDamage()
                + ", backedUpChunks=" + biomeManager.getBackedUpChunkCount());
            return true;
        }

        String sub = args[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "on":
                config.setEnabled(true);
                config.setRestoreMode(false);
                plugin.getConfig().set("enabled", true);
                plugin.getConfig().set("restore-mode", false);
                plugin.saveConfig();
                plugin.applyWeatherNow();
                plugin.syncSnowHeightToWorlds(config.getMaxSnowLayers());
                int converted = config.isConvertBiomes() ? biomeManager.convertLoadedWorlds() : 0;
                sender.sendMessage("[WinterEvent] Winter ENABLED (" + converted
                    + " loaded chunks updated; relog or move chunks to refresh sky).");
                return true;

            case "off":
                config.setEnabled(false);
                plugin.getConfig().set("enabled", false);
                plugin.saveConfig();
                plugin.clearWeatherNow();
                plugin.syncSnowHeightToWorlds(1);
                sender.sendMessage("[WinterEvent] Winter PAUSED and weather cleared.");
                return true;

            case "restore":
                config.setEnabled(false);
                config.setRestoreMode(true);
                plugin.getConfig().set("enabled", false);
                plugin.getConfig().set("restore-mode", true);
                plugin.saveConfig();
                int restored = biomeManager.restoreLoadedWorlds();
                plugin.syncSnowHeightToWorlds(1);
                sender.sendMessage("[WinterEvent] Spring restore active (" + restored
                    + " loaded chunks restored, " + biomeManager.getBackedUpChunkCount()
                    + " remaining on future load).");
                return true;

            case "blizzard":
                if (args.length >= 2 && args[1].equalsIgnoreCase("off")) {
                    winterTask.stopBlizzard(true);
                    sender.sendMessage("[WinterEvent] Blizzard stopped.");
                    return true;
                }
                int mins = config.getBlizzardDurationMinutes();
                if (args.length >= 2 && !args[1].equalsIgnoreCase("on")) {
                    try {
                        mins = Math.max(1, Math.min(60, Integer.parseInt(args[1])));
                    } catch (NumberFormatException ignored) {
                        sender.sendMessage("[WinterEvent] Usage: /winter blizzard [on|off|minutes]");
                        return true;
                    }
                }
                if (!config.isEnabled()) {
                    sender.sendMessage("[WinterEvent] Enable winter first with /winter on.");
                    return true;
                }
                winterTask.startBlizzard(mins);
                sender.sendMessage("[WinterEvent] Blizzard started for " + mins + " min.");
                return true;

            case "santa":
                Player target;
                if (args.length >= 2) {
                    target = plugin.getServer().getPlayerExact(args[1]);
                    if (target == null) {
                        sender.sendMessage("[WinterEvent] Player not found: " + args[1]);
                        return true;
                    }
                } else if (sender instanceof Player p) {
                    target = p;
                } else {
                    sender.sendMessage("[WinterEvent] Usage: /winter santa <player>");
                    return true;
                }
                if (santaManager.spawnSantaVisit(target)) {
                    sender.sendMessage("[WinterEvent] Santa visited " + target.getName() + ".");
                } else {
                    sender.sendMessage("[WinterEvent] Could not spawn Santa for " + target.getName() + ".");
                }
                return true;

            case "wishes":
                List<String> wishes = santaManager.readRecentWishes(15);
                if (wishes.isEmpty()) {
                    sender.sendMessage("[WinterEvent] No letters to Santa yet.");
                } else {
                    sender.sendMessage("[WinterEvent] Recent letters to Santa (" + wishes.size() + "):");
                    for (String line : wishes) {
                        sender.sendMessage(" §7- §f" + line);
                    }
                }
                return true;

            case "clean":
                int removed = 0;
                for (World w : plugin.getServer().getWorlds()) {
                    List<Entity> copy = new ArrayList<>(w.getEntities());
                    for (Entity e : copy) {
                        if (e.getScoreboardTags().contains(WinterTask.GOLEM_TAG)
                            || e.getScoreboardTags().contains(SantaManager.SANTA_TAG)) {
                            e.remove();
                            removed++;
                        }
                    }
                }
                sender.sendMessage("[WinterEvent] Removed " + removed + " winter snowmen/Santa entities.");
                return true;

            case "thaw":
                if (!(sender instanceof Player player)) {
                    sender.sendMessage("[WinterEvent] Usage in-game: /winter thaw [radius]");
                    return true;
                }
                int radius = 16;
                if (args.length >= 2) {
                    try {
                        radius = Math.max(1, Math.min(64, Integer.parseInt(args[1])));
                    } catch (NumberFormatException ignored) {
                        sender.sendMessage("[WinterEvent] Invalid radius. Usage: /winter thaw [1-64]");
                        return true;
                    }
                }
                int[] cleared = thawAround(player, radius);
                sender.sendMessage("[WinterEvent] Thawed " + cleared[0] + " snow and " + cleared[1]
                    + " ice blocks in radius " + radius + ".");
                return true;

            case "reload":
                plugin.reloadPluginConfig();
                if (config.isEnabled()) {
                    plugin.applyWeatherNow();
                    plugin.syncSnowHeightToWorlds(config.getMaxSnowLayers());
                }
                sender.sendMessage("[WinterEvent] Config reloaded (active=" + config.isEnabled() + ").");
                return true;

            default:
                sender.sendMessage("Usage: /winter <on|off|restore|thaw|blizzard|santa|wishes|clean|reload|status>");
                return true;
        }
    }

    private static int[] thawAround(Player player, int radius) {
        World w = player.getWorld();
        Location loc = player.getLocation();
        int px = loc.getBlockX();
        int pz = loc.getBlockZ();
        int minY = w.getMinHeight();
        int maxY = w.getMaxHeight() - 2;
        int r2 = radius * radius;
        int snowRemoved = 0;
        int iceThawed = 0;

        for (int dx = -radius; dx <= radius; dx++) {
            for (int dz = -radius; dz <= radius; dz++) {
                if (dx * dx + dz * dz > r2) {
                    continue;
                }
                int x = px + dx;
                int z = pz + dz;
                if (!w.isChunkLoaded(x >> 4, z >> 4)) {
                    continue;
                }
                int topY = w.getHighestBlockYAt(x, z, HeightMap.WORLD_SURFACE);
                if (topY < minY || topY > maxY) {
                    continue;
                }
                // Scan slightly above WORLD_SURFACE (catches any legacy floating snow)
                // and downward through stacked snowdrifts & tree canopies to ground surface.
                int scanTop = Math.min(maxY, topY + 4);
                int scanBottom = Math.max(minY, topY - 24);
                boolean hitSolidGround = false;
                for (int sy = scanTop; sy >= scanBottom; sy--) {
                    Block b = w.getBlockAt(x, sy, z);
                    Material m = b.getType();
                    if (m == Material.SNOW) {
                        b.setType(Material.AIR, false);
                        snowRemoved++;
                        if (sy - 1 >= minY) {
                            WinterTask.clearSnowyFlag(w.getBlockAt(x, sy - 1, z));
                        }
                    } else if (m == Material.ICE) {
                        b.setType(Material.WATER, false);
                        iceThawed++;
                        hitSolidGround = true;
                    } else if (m == Material.AIR || m == Material.CAVE_AIR || m == Material.VOID_AIR
                        || m.name().endsWith("_LEAVES") || m.name().endsWith("_LOG")
                        || !m.isOccluding()) {
                        // Continue scanning down through canopy / tall grass / air gaps
                        WinterTask.clearSnowyFlag(b);
                    } else {
                        WinterTask.clearSnowyFlag(b);
                        if (hitSolidGround) {
                            break;
                        }
                        hitSolidGround = true;
                        // Stop once we pass the first solid ground block (leaves caves untouched)
                        break;
                    }
                }
            }
        }
        return new int[] { snowRemoved, iceThawed };
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        if (!hasAdminPermission(sender) || args.length != 1) {
            return Collections.emptyList();
        }
        String prefix = args[0].toLowerCase(Locale.ROOT);
        List<String> matches = new ArrayList<>();
        for (String sub : SUBCOMMANDS) {
            if (sub.startsWith(prefix)) {
                matches.add(sub);
            }
        }
        return matches;
    }

    private static boolean hasAdminPermission(CommandSender sender) {
        return sender.isOp() || sender.hasPermission("winterevent.admin");
    }
}
