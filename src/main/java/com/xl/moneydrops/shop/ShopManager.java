package com.xl.moneydrops.shop;

import com.xl.moneydrops.MoneyUtils;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Manages the money shop system.
 * Loads items from config and handles purchases.
 */
public class ShopManager {

    private final JavaPlugin plugin;
    private final Economy economy;
    private final Map<Integer, ShopItem> shopItems;

    public ShopManager(JavaPlugin plugin, Economy economy) {
        this.plugin = plugin;
        this.economy = economy;
        this.shopItems = new HashMap<>();
        loadShopItems();
    }

    /**
     * Load shop items from config.
     */
    public void loadShopItems() {
        shopItems.clear();

        ConfigurationSection itemsSection = plugin.getConfig().getConfigurationSection("shop.items");
        if (itemsSection == null) {
            plugin.getLogger().warning("No shop items found in config!");
            return;
        }

        for (String key : itemsSection.getKeys(false)) {
            ConfigurationSection itemSection = itemsSection.getConfigurationSection(key);
            if (itemSection == null)
                continue;

            try {
                int slot = itemSection.getInt("slot", 0);
                Material material = Material.valueOf(itemSection.getString("material", "STONE").toUpperCase());
                int amount = itemSection.getInt("amount", 1);
                int price = itemSection.getInt("price", 100);
                String displayName = MoneyUtils.colorize(itemSection.getString("display-name", key));

                List<String> lore = new ArrayList<>();
                if (itemSection.contains("lore")) {
                    for (String line : itemSection.getStringList("lore")) {
                        lore.add(MoneyUtils.colorize(line));
                    }
                }
                // Add price line if not already in lore
                boolean hasPrice = lore.stream().anyMatch(l -> l.contains("Price"));
                if (!hasPrice) {
                    lore.add("");
                    lore.add("§7Price: §a$" + price);
                }
                lore.add("§eClick to purchase!");

                ShopItem shopItem = new ShopItem(key, material, amount, price, displayName, lore);
                shopItems.put(slot, shopItem);

            } catch (IllegalArgumentException e) {
                plugin.getLogger().warning("Invalid shop item: " + key + " - " + e.getMessage());
            }
        }

        plugin.getLogger().info("Loaded " + shopItems.size() + " shop items!");
    }

    /**
     * Open the shop GUI for a player.
     */
    public void openShop(Player player) {
        if (!plugin.getConfig().getBoolean("features.shop", true)) {
            player.sendMessage(MoneyUtils.colorize(
                    plugin.getConfig().getString("messages.feature-disabled", "&cThis feature is disabled.")));
            return;
        }

        String title = MoneyUtils.colorize(plugin.getConfig().getString("shop.title", "&6&lMoney Shop"));
        int rows = plugin.getConfig().getInt("shop.rows", 4);
        rows = Math.max(1, Math.min(6, rows)); // Clamp between 1-6

        Inventory gui = Bukkit.createInventory(null, rows * 9, title);

        // Add shop items
        for (Map.Entry<Integer, ShopItem> entry : shopItems.entrySet()) {
            int slot = entry.getKey();
            ShopItem shopItem = entry.getValue();

            if (slot >= 0 && slot < gui.getSize()) {
                gui.setItem(slot, shopItem.createDisplayItem());
            }
        }

        // Fill empty slots with glass panes
        ItemStack filler = new ItemStack(Material.GRAY_STAINED_GLASS_PANE);
        ItemMeta fillerMeta = filler.getItemMeta();
        if (fillerMeta != null) {
            fillerMeta.setDisplayName(" ");
            filler.setItemMeta(fillerMeta);
        }

        for (int i = 0; i < gui.getSize(); i++) {
            if (gui.getItem(i) == null) {
                gui.setItem(i, filler);
            }
        }

        // Add balance display
        ItemStack balanceItem = new ItemStack(Material.GOLD_INGOT);
        ItemMeta balanceMeta = balanceItem.getItemMeta();
        if (balanceMeta != null) {
            double balance = economy.getBalance(player);
            balanceMeta.setDisplayName("§6Your Balance: §a$" + String.format("%.2f", balance));

            // Count physical nuggets too
            int nuggets = countPlayerNuggets(player);
            List<String> lore = new ArrayList<>();
            lore.add("§7Bank: §a$" + String.format("%.2f", balance));
            lore.add("§7Nuggets: §e" + nuggets);
            lore.add("§7Total: §a$" + String.format("%.2f", balance + nuggets));
            balanceMeta.setLore(lore);

            balanceItem.setItemMeta(balanceMeta);
        }
        gui.setItem(gui.getSize() - 5, balanceItem); // Bottom center

        player.openInventory(gui);
    }

    /**
     * Handle a shop purchase.
     * 
     * @param player The player making the purchase
     * @param slot   The slot that was clicked
     * @return true if purchase was successful
     */
    public boolean handlePurchase(Player player, int slot) {
        ShopItem item = shopItems.get(slot);
        if (item == null)
            return false;

        int price = item.getPrice();
        double bankBalance = economy.getBalance(player);
        int nuggetBalance = countPlayerNuggets(player);
        double totalBalance = bankBalance + nuggetBalance;

        if (totalBalance < price) {
            String message = plugin.getConfig().getString("messages.shop-no-funds",
                    "&cYou don't have enough money! Need &e${price}&c.");
            message = message.replace("${price}", "$" + price);
            player.sendMessage(MoneyUtils.colorize(message));
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1, 1);
            return false;
        }

        // Check inventory space
        if (player.getInventory().firstEmpty() == -1) {
            player.sendMessage("§cYour inventory is full!");
            player.playSound(player.getLocation(), Sound.ENTITY_VILLAGER_NO, 1, 1);
            return false;
        }

        // Deduct from bank first, then nuggets if needed
        int remaining = price;

        if (bankBalance >= remaining) {
            economy.withdrawPlayer(player, remaining);
            remaining = 0;
        } else {
            if (bankBalance > 0) {
                economy.withdrawPlayer(player, bankBalance);
                remaining -= (int) bankBalance;
            }
            // Remove nuggets for the rest
            removeNuggets(player, remaining);
        }

        // Give item
        ItemStack purchasedItem = item.createPurchaseItem();
        player.getInventory().addItem(purchasedItem);

        // Success message
        String message = plugin.getConfig().getString("messages.shop-purchase",
                "&aYou purchased ${item} for &e${price}&a!");
        message = message.replace("${item}", item.getDisplayName());
        message = message.replace("${price}", "$" + price);
        player.sendMessage(MoneyUtils.colorize(message));
        player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1, 1.5f);

        return true;
    }

    /**
     * Count how many money nuggets a player has.
     */
    private int countPlayerNuggets(Player player) {
        int count = 0;
        for (ItemStack item : player.getInventory().getContents()) {
            if (MoneyUtils.isValidMoney(item)) {
                count += item.getAmount();
            }
        }
        return count;
    }

    /**
     * Remove a specific amount of money nuggets from player inventory.
     */
    private void removeNuggets(Player player, int amount) {
        int remaining = amount;
        ItemStack[] contents = player.getInventory().getContents();

        for (int i = 0; i < contents.length && remaining > 0; i++) {
            ItemStack item = contents[i];
            if (MoneyUtils.isValidMoney(item)) {
                int itemAmount = item.getAmount();
                if (itemAmount <= remaining) {
                    player.getInventory().setItem(i, null);
                    remaining -= itemAmount;
                } else {
                    item.setAmount(itemAmount - remaining);
                    remaining = 0;
                }
            }
        }
    }

    /**
     * Get the shop title for inventory checking.
     */
    public String getShopTitle() {
        return MoneyUtils.colorize(plugin.getConfig().getString("shop.title", "&6&lMoney Shop"));
    }

    /**
     * Reload shop items from config.
     */
    public void reload() {
        loadShopItems();
    }

    /**
     * Inner class representing a shop item.
     */
    public static class ShopItem {
        private final String key;
        private final Material material;
        private final int amount;
        private final int price;
        private final String displayName;
        private final List<String> lore;

        public ShopItem(String key, Material material, int amount, int price, String displayName, List<String> lore) {
            this.key = key;
            this.material = material;
            this.amount = amount;
            this.price = price;
            this.displayName = displayName;
            this.lore = lore;
        }

        public int getPrice() {
            return price;
        }

        public String getDisplayName() {
            return displayName;
        }

        /**
         * Create the display item for the shop GUI.
         */
        public ItemStack createDisplayItem() {
            ItemStack item = new ItemStack(material, amount);
            ItemMeta meta = item.getItemMeta();
            if (meta != null) {
                meta.setDisplayName(displayName);
                meta.setLore(lore);
                item.setItemMeta(meta);
            }
            return item;
        }

        /**
         * Create the actual item to give to the player.
         */
        public ItemStack createPurchaseItem() {
            return new ItemStack(material, amount);
        }
    }
}
