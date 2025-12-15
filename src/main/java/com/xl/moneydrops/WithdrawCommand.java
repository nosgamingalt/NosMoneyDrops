package com.xl.moneydrops;

import net.milkbowl.vault.economy.Economy;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

public class WithdrawCommand implements CommandExecutor {

    private final MoneyDropsPlugin plugin;
    private final Economy economy;
    public static final NamespacedKey NBT_KEY;

    static {
        // Use your plugin's namespace key (replace with your plugin's actual instance if needed)
        NBT_KEY = new NamespacedKey("moneydrops", "money");
    }

    public WithdrawCommand(MoneyDropsPlugin plugin, Economy economy) {
        this.plugin = plugin;
        this.economy = economy;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {

        if (!(sender instanceof Player)) {
            sender.sendMessage("Only players can use this.");
            return true;
        }

        Player player = (Player) sender;

        if (args.length != 1) {
            player.sendMessage("§cUsage: /withdrawmoney <amount>");
            return true;
        }

        int amount;
        try {
            amount = Integer.parseInt(args[0]);
        } catch (NumberFormatException e) {
            player.sendMessage("§cPlease enter a valid number.");
            return true;
        }

        if (amount <= 0 || amount % 100 != 0) {
            player.sendMessage("§cAmount must be a positive number divisible by 100.");
            return true;
        }

        // Count how many redeemable gold nuggets player currently has
        int nuggetsCount = 0;
        for (ItemStack item : player.getInventory().getContents()) {
            if (item != null && item.getType() == Material.GOLD_NUGGET && item.hasItemMeta()) {
                ItemMeta meta = item.getItemMeta();
                if (meta.getPersistentDataContainer().has(NBT_KEY, PersistentDataType.INTEGER)
                        && "§6§lRedeemable Money".equals(meta.getDisplayName())) {
                    nuggetsCount += item.getAmount();
                }
            }
        }

        if (nuggetsCount >= 64) {
            player.sendMessage("§cYou already have 64 or more redeemable nuggets. You can redeem them first.");
            return true;
        }

        double playerBalance = economy.getBalance(player);
        if (playerBalance < amount) {
            player.sendMessage("§cYou don't have enough money.");
            return true;
        }

        // Withdraw money from economy
        economy.withdrawPlayer(player, amount);

        int nuggetCount = amount / 100;

        // Create the redeemable nugget item stack
        ItemStack nugget = new ItemStack(Material.GOLD_NUGGET, 1);
        ItemMeta meta = nugget.getItemMeta();
        meta.setDisplayName("§6§lRedeemable Money");
        meta.getPersistentDataContainer().set(NBT_KEY, PersistentDataType.INTEGER, 100);
        nugget.setItemMeta(meta);

        // Calculate how many nuggets to give without exceeding 64 total
        int nuggetsToGive = Math.min(nuggetCount, 64 - nuggetsCount);

        for (int i = 0; i < nuggetsToGive; i++) {
            player.getInventory().addItem(nugget.clone());
        }

        player.sendMessage("§aWithdrew $" + (nuggetsToGive * 100) + " into " + nuggetsToGive + " redeemable nuggets.");

        return true;
    }
}
