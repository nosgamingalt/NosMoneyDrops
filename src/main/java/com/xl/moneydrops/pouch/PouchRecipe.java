package com.xl.moneydrops.pouch;

import com.xl.moneydrops.MoneyUtils;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Handles money pouch crafting recipes.
 */
public class PouchRecipe {

    private final JavaPlugin plugin;

    public PouchRecipe(JavaPlugin plugin) {
        this.plugin = plugin;
    }

    /**
     * Register the money pouch crafting recipe.
     * Recipe: Gold block in center, surrounded by leather.
     * 
     * L L L
     * L G L
     * L L L
     */
    public void registerRecipe() {
        if (!plugin.getConfig().getBoolean("money-pouch.craft-recipe", true)) {
            return;
        }

        ItemStack pouch = MoneyUtils.createMoneyPouch(0);
        NamespacedKey key = new NamespacedKey(plugin, "money_pouch");

        ShapedRecipe recipe = new ShapedRecipe(key, pouch);
        recipe.shape("LLL", "LGL", "LLL");
        recipe.setIngredient('L', Material.LEATHER);
        recipe.setIngredient('G', Material.GOLD_BLOCK);

        Bukkit.addRecipe(recipe);
        plugin.getLogger().info("Money Pouch crafting recipe registered!");
    }

    /**
     * Unregister the crafting recipe (for reloads).
     */
    public void unregisterRecipe() {
        NamespacedKey key = new NamespacedKey(plugin, "money_pouch");
        Bukkit.removeRecipe(key);
    }
}
