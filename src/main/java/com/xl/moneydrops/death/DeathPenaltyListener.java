package com.xl.moneydrops.death;

import com.xl.moneydrops.MoneyUtils;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Handles death penalty system.
 * Players drop a percentage of their money on death.
 */
public class DeathPenaltyListener implements Listener {

    private final JavaPlugin plugin;
    private final Economy economy;

    public DeathPenaltyListener(JavaPlugin plugin, Economy economy) {
        this.plugin = plugin;
        this.economy = economy;
    }

    @EventHandler(priority = EventPriority.NORMAL)
    public void onPlayerDeath(PlayerDeathEvent event) {
        // Check if feature is enabled
        if (!plugin.getConfig().getBoolean("features.death-penalty", true)) {
            return;
        }

        Player player = event.getEntity();
        double balance = economy.getBalance(player);

        // Check minimum balance threshold
        double minBalance = plugin.getConfig().getDouble("death-penalty.min-balance", 100);
        if (balance < minBalance) {
            return;
        }

        // Calculate penalty amount
        double percentage = plugin.getConfig().getDouble("death-penalty.percentage", 10.0);
        int maxDrop = plugin.getConfig().getInt("death-penalty.max-drop", 1000);

        int penaltyAmount = (int) (balance * (percentage / 100.0));
        penaltyAmount = Math.min(penaltyAmount, maxDrop);

        if (penaltyAmount <= 0) {
            return;
        }

        // Withdraw from economy
        economy.withdrawPlayer(player, penaltyAmount);

        // Drop as nuggets or just deduct
        boolean dropAsNuggets = plugin.getConfig().getBoolean("death-penalty.drop-as-nuggets", true);

        if (dropAsNuggets) {
            // Drop physical nuggets that can be picked up
            int remaining = penaltyAmount;
            while (remaining > 0) {
                int toDrop = Math.min(remaining, 64);
                ItemStack nuggets = MoneyUtils.createMoneyItem(toDrop);
                player.getWorld().dropItemNaturally(player.getLocation(), nuggets);
                remaining -= toDrop;
            }
        }

        // Send death message to player
        String deathMessage = plugin.getConfig().getString("death-penalty.message",
                "&cYou dropped &4${amount}&c on death!");
        deathMessage = deathMessage.replace("${amount}", "$" + penaltyAmount);
        player.sendMessage(MoneyUtils.colorize(deathMessage));

        // If there's a killer, send them a message too
        Player killer = player.getKiller();
        if (killer != null && dropAsNuggets) {
            String killerMessage = plugin.getConfig().getString("death-penalty.killer-message",
                    "&aYou can pick up &e${amount}&a dropped by your victim!");
            killerMessage = killerMessage.replace("${amount}", "$" + penaltyAmount);
            killer.sendMessage(MoneyUtils.colorize(killerMessage));
        }
    }
}
