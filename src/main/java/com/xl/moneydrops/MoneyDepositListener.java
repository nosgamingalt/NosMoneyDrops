package com.xl.moneydrops;

import net.milkbowl.vault.economy.Economy;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;

/**
 * Listener for right-clicking money items to deposit them.
 */
public class MoneyDepositListener implements Listener {

    private final Economy economy;

    public MoneyDepositListener(Economy economy) {
        this.economy = economy;
    }

    @EventHandler
    public void onItemRightClick(PlayerInteractEvent event) {
        // Only handle right-click actions
        if (event.getAction() != Action.RIGHT_CLICK_AIR && event.getAction() != Action.RIGHT_CLICK_BLOCK) {
            return;
        }

        Player player = event.getPlayer();
        ItemStack item = player.getInventory().getItemInMainHand();

        // Check if holding valid money
        if (!MoneyUtils.isValidMoney(item)) {
            return;
        }

        // Cancel the interaction
        event.setCancelled(true);

        // Deposit the money
        int amount = item.getAmount();
        economy.depositPlayer(player, amount);

        // Remove the item
        player.getInventory().setItemInMainHand(null);

        // Send message and play sound
        player.sendMessage("§aDeposited $" + amount + " into your bank!");
        player.playSound(player.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 1, 1);
    }
}
