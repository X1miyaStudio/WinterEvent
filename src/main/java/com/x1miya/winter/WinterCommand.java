package com.x1miya.winter;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

import org.bukkit.World;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Entity;

public final class WinterCommand implements CommandExecutor, TabCompleter {

    private static final List<String> SUBCOMMANDS = Arrays.asList(
        "on", "off", "restore", "clean", "reload", "status"
    );

    private final WinterPlugin plugin;
    private final WinterConfig config;
    private final BiomeManager biomeManager;

    public WinterCommand(WinterPlugin plugin, WinterConfig config, BiomeManager biomeManager) {
        this.plugin = plugin;
        this.config = config;
        this.biomeManager = biomeManager;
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

            case "clean":
                int removed = 0;
                for (World w : plugin.getServer().getWorlds()) {
                    List<Entity> copy = new ArrayList<>(w.getEntities());
                    for (Entity e : copy) {
                        if (e.getScoreboardTags().contains(WinterTask.GOLEM_TAG)) {
                            e.remove();
                            removed++;
                        }
                    }
                }
                sender.sendMessage("[WinterEvent] Removed " + removed + " winter snowmen.");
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
                sender.sendMessage("Usage: /winter <on|off|restore|clean|reload|status>");
                return true;
        }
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
