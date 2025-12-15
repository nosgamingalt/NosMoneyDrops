package com.xl.moneydrops.shop;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Event listener for shop GUI interactions.
 */
public class ShopListener implements Listener {

    private final ShopManager shopManager;

    public ShopListener(JavaPlugin plugin, ShopManager shopManager) {
        this.shopManager = shopManager;
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player))
            return;

        String title = event.getView().getTitle();
        if (!title.equals(shopManager.getShopTitle()))
            return;

        event.setCancelled(true);

        Player player = (Player) event.getWhoClicked();
        ItemStack clicked = event.getCurrentItem();

        if (clicked == null || !clicked.hasItemMeta())
            return;

        String name = clicked.getItemMeta().getDisplayName();

        // Ignore filler panes and balance display
        if (name.equals(" ") || name.contains("Your Balance"))
            return;

        // Try to purchase
        int slot = event.getRawSlot();
        shopManager.handlePurchase(player, slot);
    }
}
