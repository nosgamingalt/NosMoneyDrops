package com.xl.moneydrops;

import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Arrays;
import java.util.Collections;

/**
 * Command handler for the main /moneydrops command.
 * Opens a GUI for depositing and withdrawing money.
 */
public class DepositCommand implements CommandExecutor {

    private final JavaPlugin plugin;
    private final Economy economy;

    public DepositCommand(JavaPlugin plugin, Economy economy) {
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

        // Check for reload subcommand
        if (args.length > 0 && args[0].equalsIgnoreCase("reload")) {
            if (!player.hasPermission("moneydrops.admin")) {
                player.sendMessage(MoneyUtils
                        .colorize(plugin.getConfig().getString("messages.no-permission", "&cNo permission!")));
                return true;
            }

            plugin.reloadConfig();
            if (plugin instanceof MoneyDropsPlugin) {
                ((MoneyDropsPlugin) plugin).reloadPlugin();
            }
            player.sendMessage(MoneyUtils
                    .colorize(plugin.getConfig().getString("messages.reload-success", "&aConfiguration reloaded!")));
            return true;
        }

        openDepositGUI(player);
        return true;
    }

    /**
     * Open the deposit/withdraw GUI for a player.
     */
    private void openDepositGUI(Player player) {
        Inventory gui = Bukkit.createInventory(null, 27, "§6Money Deposit");

        // Get current balance
        double balance = economy.getBalance(player);
        int nuggetCount = countNuggets(player);

        // Balance display (center top)
        ItemStack balanceItem = new ItemStack(Material.GOLD_BLOCK);
        ItemMeta balanceMeta = balanceItem.getItemMeta();
        balanceMeta.setDisplayName("§6Your Balance");
        balanceMeta.setLore(Arrays.asList(
                "§7Bank: §a$" + String.format("%.2f", balance),
                "§7Nuggets: §e" + nuggetCount,
                "§7Total: §a$" + String.format("%.2f", balance + nuggetCount)));
        balanceItem.setItemMeta(balanceMeta);
        gui.setItem(4, balanceItem);

        // --- DEPOSIT OPTIONS ---

        // Deposit 1
        ItemStack depositOne = new ItemStack(Material.GOLD_NUGGET);
        ItemMeta depositOneMeta = depositOne.getItemMeta();
        depositOneMeta.setDisplayName("§aDeposit 1 Money");
        depositOneMeta.setLore(Collections.singletonList("§7Click to deposit 1 nugget to bank."));
        depositOne.setItemMeta(depositOneMeta);
        gui.setItem(10, depositOne);

        // Deposit All
        ItemStack depositAll = new ItemStack(Material.GOLD_INGOT);
        ItemMeta depositAllMeta = depositAll.getItemMeta();
        depositAllMeta.setDisplayName("§bDeposit All Money");
        depositAllMeta.setLore(Collections.singletonList("§7Click to deposit all nuggets to bank."));
        depositAll.setItemMeta(depositAllMeta);
        gui.setItem(11, depositAll);

        // --- WITHDRAW OPTIONS ---

        // Withdraw 1
        ItemStack withdraw1 = new ItemStack(Material.GOLD_NUGGET);
        ItemMeta withdraw1Meta = withdraw1.getItemMeta();
        withdraw1Meta.setDisplayName("§eWithdraw 1 Nugget");
        withdraw1Meta.setLore(Collections.singletonList("§7Click to withdraw $1 as nugget."));
        withdraw1.setItemMeta(withdraw1Meta);
        gui.setItem(15, withdraw1);

        // Withdraw 64
        ItemStack withdraw64 = new ItemStack(Material.GOLD_INGOT);
        ItemMeta withdraw64Meta = withdraw64.getItemMeta();
        withdraw64Meta.setDisplayName("§6Withdraw 64 Nuggets");
        withdraw64Meta.setLore(Collections.singletonList("§7Click to withdraw $64 as nuggets."));
        withdraw64.setItemMeta(withdraw64Meta);
        gui.setItem(16, withdraw64);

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
     * Handle inventory click events for the deposit GUI.
     */
    public void handleClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player))
            return;
        Player player = (Player) event.getWhoClicked();

        if (!event.getView().getTitle().equals("§6Money Deposit"))
            return;

        event.setCancelled(true);

        ItemStack clicked = event.getCurrentItem();
        if (clicked == null || !clicked.hasItemMeta())
            return;

        String name = clicked.getItemMeta().getDisplayName();

        if (name.equals("§aDeposit 1 Money")) {
            if (removeMoneyNuggets(player, 1)) {
                economy.depositPlayer(player, 1);
                player.sendMessage(MoneyUtils.colorize(plugin.getConfig()
                        .getString("messages.deposited", "&aDeposited ${amount}!").replace("${amount}", "$1")));
                player.playSound(player.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1, 1);
            } else {
                player.sendMessage(MoneyUtils.colorize(plugin.getConfig().getString("messages.no-money-nuggets",
                        "&cYou don't have any money nuggets.")));
            }

        } else if (name.equals("§bDeposit All Money")) {
            int removed = removeAllMoneyNuggets(player);
            if (removed > 0) {
                economy.depositPlayer(player, removed);
                player.sendMessage(
                        MoneyUtils.colorize(plugin.getConfig().getString("messages.deposited", "&aDeposited ${amount}!")
                                .replace("${amount}", "$" + removed)));
                player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1, 1);
            } else {
                player.sendMessage(MoneyUtils.colorize(plugin.getConfig().getString("messages.no-money-nuggets",
                        "&cYou don't have any money nuggets.")));
            }

        } else if (name.equals("§6Withdraw 64 Nuggets")) {
            withdrawNuggets(player, 64);

        } else if (name.equals("§eWithdraw 1 Nugget")) {
            withdrawNuggets(player, 1);
        }
    }

    /**
     * Withdraw nuggets from player's bank balance.
     */
    private void withdrawNuggets(Player player, int amount) {
        if (economy.getBalance(player) < amount) {
            player.sendMessage("§cYou need at least $" + amount + " to withdraw.");
            return;
        }
        if (player.getInventory().firstEmpty() == -1) {
            player.sendMessage("§cYou need an empty inventory slot.");
            return;
        }

        economy.withdrawPlayer(player, amount);

        ItemStack stack = MoneyUtils.createMoneyItem(amount);
        player.getInventory().addItem(stack);

        player.sendMessage(MoneyUtils.colorize(plugin.getConfig()
                .getString("messages.withdrawn", "&aWithdrew ${amount}!").replace("${amount}", "$" + amount)));
        player.playSound(player.getLocation(), Sound.ENTITY_ITEM_PICKUP, 1, 1);
    }

    /**
     * Remove a specific amount of money nuggets from player inventory.
     */
    private boolean removeMoneyNuggets(Player player, int count) {
        int removed = 0;
        ItemStack[] contents = player.getInventory().getContents();
        for (int i = 0; i < contents.length; i++) {
            ItemStack item = contents[i];
            if (MoneyUtils.isValidMoney(item)) {
                int amt = item.getAmount();
                if (amt <= (count - removed)) {
                    player.getInventory().setItem(i, null);
                    removed += amt;
                } else {
                    item.setAmount(amt - (count - removed));
                    removed = count;
                }
                if (removed >= count)
                    break;
            }
        }
        return removed == count;
    }

    /**
     * Remove all money nuggets from player inventory.
     */
    private int removeAllMoneyNuggets(Player player) {
        int total = 0;
        ItemStack[] contents = player.getInventory().getContents();
        for (int i = 0; i < contents.length; i++) {
            ItemStack item = contents[i];
            if (MoneyUtils.isValidMoney(item)) {
                total += item.getAmount();
                player.getInventory().setItem(i, null);
            }
        }
        return total;
    }

    /**
     * Count money nuggets in player inventory.
     */
    private int countNuggets(Player player) {
        int count = 0;
        for (ItemStack item : player.getInventory().getContents()) {
            if (MoneyUtils.isValidMoney(item)) {
                count += item.getAmount();
            }
        }
        return count;
    }
}
