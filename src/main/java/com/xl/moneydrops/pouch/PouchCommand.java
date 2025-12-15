package com.xl.moneydrops.pouch;

import com.xl.moneydrops.MoneyUtils;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Command handler for money pouch operations.
 * Commands: /pouch, /pouch deposit, /pouch give <player>
 */
public class PouchCommand implements CommandExecutor, TabCompleter {

    private final JavaPlugin plugin;
    private final Economy economy;

    public PouchCommand(JavaPlugin plugin, Economy economy) {
        this.plugin = plugin;
        this.economy = economy;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage("§cOnly players can use this command!");
            return true;
        }

        Player player = (Player) sender;

        // Check if feature is enabled
        if (!plugin.getConfig().getBoolean("features.money-pouch", true)) {
            player.sendMessage(MoneyUtils.colorize(
                    plugin.getConfig().getString("messages.feature-disabled", "&cThis feature is disabled.")));
            return true;
        }

        if (args.length == 0) {
            // /pouch - Show pouch balance or give info
            showPouchInfo(player);
            return true;
        }

        String subCommand = args[0].toLowerCase();

        switch (subCommand) {
            case "deposit":
                depositPouchMoney(player);
                break;
            case "add":
                addToPouch(player, args);
                break;
            case "give":
                if (!player.hasPermission("moneydrops.admin")) {
                    player.sendMessage(MoneyUtils
                            .colorize(plugin.getConfig().getString("messages.no-permission", "&cNo permission!")));
                    return true;
                }
                if (args.length < 2) {
                    player.sendMessage("§cUsage: /pouch give <player>");
                    return true;
                }
                givePouch(player, args[1]);
                break;
            case "withdraw":
                withdrawFromPouch(player, args);
                break;
            default:
                player.sendMessage("§cUsage: /pouch [add <amount>|deposit|withdraw <amount>|give <player>]");
                player.sendMessage("§7  add - Transfer money from bank to pouch");
                player.sendMessage("§7  deposit - Transfer money from pouch to bank");
                player.sendMessage("§7  withdraw - Convert pouch money to nuggets");
        }

        return true;
    }

    /**
     * Show pouch info or open pouch GUI
     */
    private void showPouchInfo(Player player) {
        ItemStack pouch = findPouch(player);

        if (pouch == null) {
            player.sendMessage("§cYou don't have a money pouch!");
            player.sendMessage("§7Tip: Get one with §e/pouch give " + player.getName() + " §7(admin) or craft one!");
            return;
        }

        int balance = MoneyUtils.getPouchBalance(pouch);
        int capacity = plugin.getConfig().getInt("money-pouch.capacity", 10000);

        // Create GUI to show pouch info
        Inventory gui = Bukkit.createInventory(null, 27, "§6§lMoney Pouch");

        // Balance display
        ItemStack balanceItem = new ItemStack(Material.GOLD_INGOT);
        ItemMeta balanceMeta = balanceItem.getItemMeta();
        balanceMeta.setDisplayName("§6Balance: §a$" + balance);
        balanceMeta.setLore(Arrays.asList(
                "§7Capacity: §e$" + capacity,
                "§7Space left: §e$" + (capacity - balance)));
        balanceItem.setItemMeta(balanceMeta);
        gui.setItem(4, balanceItem);

        // Deposit to bank button
        ItemStack depositItem = new ItemStack(Material.CHEST);
        ItemMeta depositMeta = depositItem.getItemMeta();
        depositMeta.setDisplayName("§aDeposit All to Bank");
        depositMeta.setLore(Collections.singletonList("§7Click to deposit pouch money to your bank"));
        depositItem.setItemMeta(depositMeta);
        gui.setItem(11, depositItem);

        // Withdraw button
        ItemStack withdrawItem = new ItemStack(Material.GOLD_NUGGET);
        ItemMeta withdrawMeta = withdrawItem.getItemMeta();
        withdrawMeta.setDisplayName("§eWithdraw as Nuggets");
        withdrawMeta.setLore(Collections.singletonList("§7Click to withdraw pouch money as nuggets"));
        withdrawItem.setItemMeta(withdrawMeta);
        gui.setItem(15, withdrawItem);

        // Fill empty slots with glass panes
        ItemStack filler = new ItemStack(Material.BLACK_STAINED_GLASS_PANE);
        ItemMeta fillerMeta = filler.getItemMeta();
        fillerMeta.setDisplayName(" ");
        filler.setItemMeta(fillerMeta);
        for (int i = 0; i < 27; i++) {
            if (gui.getItem(i) == null) {
                gui.setItem(i, filler);
            }
        }

        player.openInventory(gui);
    }

    /**
     * Add money from bank to pouch
     */
    private void addToPouch(Player player, String[] args) {
        ItemStack pouch = findPouch(player);

        if (pouch == null) {
            player.sendMessage("§cYou don't have a money pouch!");
            return;
        }

        if (args.length < 2) {
            player.sendMessage("§cUsage: /pouch add <amount>");
            return;
        }

        int amount;
        try {
            amount = Integer.parseInt(args[1]);
        } catch (NumberFormatException e) {
            player.sendMessage("§cInvalid amount!");
            return;
        }

        if (amount <= 0) {
            player.sendMessage("§cAmount must be positive!");
            return;
        }

        // Check bank balance
        double bankBalance = economy.getBalance(player);
        if (bankBalance < amount) {
            player.sendMessage(
                    "§cYou don't have enough money in your bank! Balance: §e$" + String.format("%.2f", bankBalance));
            return;
        }

        // Check pouch capacity
        int pouchBalance = MoneyUtils.getPouchBalance(pouch);
        int capacity = plugin.getConfig().getInt("money-pouch.capacity", 10000);
        int spaceLeft = capacity - pouchBalance;

        if (spaceLeft <= 0) {
            player.sendMessage("§cYour pouch is full! Capacity: §e$" + capacity);
            return;
        }

        // Limit to available space
        int actualAmount = Math.min(amount, spaceLeft);
        if (actualAmount < amount) {
            player.sendMessage("§7Only adding §e$" + actualAmount + "§7 (pouch space limit)");
        }

        // Transfer money
        economy.withdrawPlayer(player, actualAmount);
        MoneyUtils.setPouchBalance(pouch, pouchBalance + actualAmount);

        player.sendMessage("§aAdded §e$" + actualAmount + "§a from your bank to your pouch!");
        player.sendMessage("§7Pouch balance: §e$" + (pouchBalance + actualAmount) + " / $" + capacity);
        player.playSound(player.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1, 1);
    }

    /**
     * Deposit all money from pouch to bank
     */
    private void depositPouchMoney(Player player) {
        ItemStack pouch = findPouch(player);

        if (pouch == null) {
            player.sendMessage("§cYou don't have a money pouch!");
            return;
        }

        int balance = MoneyUtils.getPouchBalance(pouch);

        if (balance <= 0) {
            player.sendMessage("§cYour pouch is empty!");
            return;
        }

        // Deposit to economy
        economy.depositPlayer(player, balance);
        MoneyUtils.setPouchBalance(pouch, 0);

        player.sendMessage("§aDeposited §e$" + balance + "§a from your pouch to your bank!");
        player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1, 1);
    }

    /**
     * Withdraw money from pouch as nuggets
     */
    private void withdrawFromPouch(Player player, String[] args) {
        ItemStack pouch = findPouch(player);

        if (pouch == null) {
            player.sendMessage("§cYou don't have a money pouch!");
            return;
        }

        int balance = MoneyUtils.getPouchBalance(pouch);

        if (balance <= 0) {
            player.sendMessage("§cYour pouch is empty! Use §e/pouch add <amount>§c to add money from your bank first.");
            return;
        }

        int amount;

        if (args.length < 2) {
            amount = balance; // Withdraw all
        } else {
            try {
                amount = Integer.parseInt(args[1]);
            } catch (NumberFormatException e) {
                player.sendMessage("§cInvalid amount!");
                return;
            }
        }

        if (amount <= 0) {
            player.sendMessage("§cAmount must be positive!");
            return;
        }

        if (amount > balance) {
            player.sendMessage("§7Only withdrawing §e$" + balance + "§7 (pouch balance)");
            amount = balance;
        }

        // Check inventory space
        if (player.getInventory().firstEmpty() == -1) {
            player.sendMessage("§cYour inventory is full!");
            return;
        }

        // Give nuggets
        int remaining = amount;
        while (remaining > 0) {
            int toGive = Math.min(remaining, 64);
            ItemStack nuggets = MoneyUtils.createMoneyItem(toGive);
            player.getInventory().addItem(nuggets);
            remaining -= toGive;
        }

        // Update pouch balance
        MoneyUtils.setPouchBalance(pouch, balance - amount);

        player.sendMessage("§aWithdrew §e$" + amount + "§a from pouch as money nuggets!");
        player.playSound(player.getLocation(), Sound.ENTITY_ITEM_PICKUP, 1, 1);
    }

    /**
     * Give a money pouch to a player (admin command)
     */
    private void givePouch(Player sender, String targetName) {
        Player target = Bukkit.getPlayer(targetName);

        if (target == null) {
            sender.sendMessage("§cPlayer not found!");
            return;
        }

        if (target.getInventory().firstEmpty() == -1) {
            sender.sendMessage("§cTarget player's inventory is full!");
            return;
        }

        ItemStack pouch = MoneyUtils.createMoneyPouch(0);
        target.getInventory().addItem(pouch);

        target.sendMessage(MoneyUtils
                .colorize(plugin.getConfig().getString("messages.pouch-received", "&aYou received a Money Pouch!")));
        sender.sendMessage("§aGave a money pouch to " + target.getName());
        target.playSound(target.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1, 1);
    }

    /**
     * Find the money pouch in a player's inventory
     */
    private ItemStack findPouch(Player player) {
        for (ItemStack item : player.getInventory().getContents()) {
            if (MoneyUtils.isMoneyPouch(item)) {
                return item;
            }
        }
        return null;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> completions = new ArrayList<>();

        if (args.length == 1) {
            List<String> options = Arrays.asList("add", "deposit", "withdraw", "give");
            for (String option : options) {
                if (option.startsWith(args[0].toLowerCase())) {
                    completions.add(option);
                }
            }
        } else if (args.length == 2 && args[0].equalsIgnoreCase("give")) {
            for (Player p : Bukkit.getOnlinePlayers()) {
                if (p.getName().toLowerCase().startsWith(args[1].toLowerCase())) {
                    completions.add(p.getName());
                }
            }
        }

        return completions;
    }
}
