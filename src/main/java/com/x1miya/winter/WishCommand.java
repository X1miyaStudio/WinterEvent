package com.x1miya.winter;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public final class WishCommand implements CommandExecutor {

    private final WinterConfig config;
    private final SantaManager santaManager;

    public WishCommand(WinterConfig config, SantaManager santaManager) {
        this.config = config;
        this.santaManager = santaManager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("[WinterEvent] This command can only be used by players.");
            return true;
        }
        if (args.length == 0) {
            ItemStack hand = player.getInventory().getItemInMainHand();
            if (santaManager.isSantaBook(hand, null)) {
                String text = santaManager.extractBookText(hand);
                if (text.isBlank()) {
                    player.sendMessage(WinterMessages.santaEmptyBook(config));
                    return true;
                }
                santaManager.processDirectWish(player, text, "book");
                return true;
            }
            player.sendMessage(WinterMessages.wishUsage(config));
            return true;
        }
        String text = String.join(" ", args);
        santaManager.processDirectWish(player, text, "cmd");
        return true;
    }
}
