package com.x1miya.winter;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

public final class WishCommand implements CommandExecutor {

    private final SantaManager santaManager;

    public WishCommand(SantaManager santaManager) {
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
                    player.sendMessage("§c[Дед Мороз] §7В книге пусто — напиши своё желание!");
                    return true;
                }
                santaManager.processDirectWish(player, text, "book");
                return true;
            }
            player.sendMessage("§c[Дед Мороз] §7Напиши пожелание: §f/wish <текст> §7или положи книгу §f«Письмо Деду Морозу» §7в бочку/сундук!");
            return true;
        }
        String text = String.join(" ", args);
        santaManager.processDirectWish(player, text, "cmd");
        return true;
    }
}
