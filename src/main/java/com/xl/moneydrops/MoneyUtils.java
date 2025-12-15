package com.xl.moneydrops;

import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Collections;

/**
 * Utility class for creating and validating money items.
 * Provides consistent NBT data across all money-related items.
 */
public class MoneyUtils {

    private static NamespacedKey moneyKey;
    private static NamespacedKey pouchKey;
    private static NamespacedKey pouchBalanceKey;

    public static final String MONEY_DISPLAY_NAME = "§aMoney";
    public static final String MONEY_LORE = "§6NOS's §fCurrency";
    public static final String POUCH_DISPLAY_NAME = "§6§lMoney Pouch";

    /**
     * Initialize the utility with the plugin instance.
     * Must be called in onEnable before using other methods.
     */
    public static void init(JavaPlugin plugin) {
        moneyKey = new NamespacedKey(plugin, "moneydropsmoney");
        pouchKey = new NamespacedKey(plugin, "moneypouch");
        pouchBalanceKey = new NamespacedKey(plugin, "pouchbalance");
    }

    /**
     * Get the NamespacedKey used for money items.
     */
    public static NamespacedKey getMoneyKey() {
        return moneyKey;
    }

    /**
     * Get the NamespacedKey used for money pouches.
     */
    public static NamespacedKey getPouchKey() {
        return pouchKey;
    }

    /**
     * Get the NamespacedKey used for pouch balance.
     */
    public static NamespacedKey getPouchBalanceKey() {
        return pouchBalanceKey;
    }

    /**
     * Create a money item (gold nugget) with the specified amount.
     * 
     * @param amount The stack size (1-64)
     * @return The money ItemStack
     */
    public static ItemStack createMoneyItem(int amount) {
        int stackSize = Math.min(Math.max(amount, 1), 64);
        ItemStack item = new ItemStack(Material.GOLD_NUGGET, stackSize);
        ItemMeta meta = item.getItemMeta();

        if (meta != null) {
            meta.setDisplayName(MONEY_DISPLAY_NAME);
            meta.setLore(Collections.singletonList(MONEY_LORE));
            meta.getPersistentDataContainer().set(moneyKey, PersistentDataType.INTEGER, 1);
            item.setItemMeta(meta);
        }

        return item;
    }

    /**
     * Check if an ItemStack is a valid money item.
     * 
     * @param item The item to check
     * @return true if the item is valid money
     */
    public static boolean isValidMoney(ItemStack item) {
        if (item == null || item.getType() != Material.GOLD_NUGGET) {
            return false;
        }
        if (!item.hasItemMeta()) {
            return false;
        }

        ItemMeta meta = item.getItemMeta();
        if (meta == null || !meta.hasDisplayName()) {
            return false;
        }
        if (!MONEY_DISPLAY_NAME.equals(meta.getDisplayName())) {
            return false;
        }

        return meta.getPersistentDataContainer().has(moneyKey, PersistentDataType.INTEGER);
    }

    /**
     * Get the monetary value of an ItemStack.
     * Returns the stack amount if valid money, 0 otherwise.
     * 
     * @param item The item to get value from
     * @return The monetary value
     */
    public static int getMoneyValue(ItemStack item) {
        if (isValidMoney(item)) {
            return item.getAmount();
        }
        return 0;
    }

    /**
     * Create a money pouch item with the specified balance.
     * 
     * @param balance The initial balance stored in the pouch
     * @return The money pouch ItemStack
     */
    public static ItemStack createMoneyPouch(int balance) {
        ItemStack pouch = new ItemStack(Material.GOLD_BLOCK);
        ItemMeta meta = pouch.getItemMeta();

        if (meta != null) {
            meta.setDisplayName(POUCH_DISPLAY_NAME);
            meta.setLore(java.util.Arrays.asList(
                    "§7A magical pouch that auto-collects money",
                    "§7Right-click to view balance",
                    "",
                    "§6Balance: §a$" + balance));
            meta.getPersistentDataContainer().set(pouchKey, PersistentDataType.INTEGER, 1);
            meta.getPersistentDataContainer().set(pouchBalanceKey, PersistentDataType.INTEGER, balance);
            pouch.setItemMeta(meta);
        }

        return pouch;
    }

    /**
     * Check if an ItemStack is a money pouch.
     * 
     * @param item The item to check
     * @return true if the item is a money pouch
     */
    public static boolean isMoneyPouch(ItemStack item) {
        if (item == null || item.getType() != Material.GOLD_BLOCK) {
            return false;
        }
        if (!item.hasItemMeta()) {
            return false;
        }

        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return false;
        }

        return meta.getPersistentDataContainer().has(pouchKey, PersistentDataType.INTEGER);
    }

    /**
     * Get the balance stored in a money pouch.
     * 
     * @param item The pouch item
     * @return The balance, or 0 if not a valid pouch
     */
    public static int getPouchBalance(ItemStack item) {
        if (!isMoneyPouch(item)) {
            return 0;
        }

        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return 0;
        }

        Integer balance = meta.getPersistentDataContainer().get(pouchBalanceKey, PersistentDataType.INTEGER);
        return balance != null ? balance : 0;
    }

    /**
     * Update the balance of a money pouch.
     * 
     * @param item       The pouch item to update
     * @param newBalance The new balance
     * @return true if successful
     */
    public static boolean setPouchBalance(ItemStack item, int newBalance) {
        if (!isMoneyPouch(item)) {
            return false;
        }

        ItemMeta meta = item.getItemMeta();
        if (meta == null) {
            return false;
        }

        meta.getPersistentDataContainer().set(pouchBalanceKey, PersistentDataType.INTEGER, newBalance);
        meta.setLore(java.util.Arrays.asList(
                "§7A magical pouch that auto-collects money",
                "§7Right-click to view balance",
                "",
                "§6Balance: §a$" + newBalance));
        item.setItemMeta(meta);
        return true;
    }

    /**
     * Translate color codes in a string (& to §).
     * 
     * @param text The text to translate
     * @return The translated text
     */
    public static String colorize(String text) {
        if (text == null)
            return "";
        return text.replace("&", "§");
    }
}
