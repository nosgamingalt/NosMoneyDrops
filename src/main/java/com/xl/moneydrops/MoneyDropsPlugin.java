package com.xl.moneydrops;

import com.xl.moneydrops.death.DeathPenaltyListener;
import com.xl.moneydrops.pouch.MoneyPouchListener;
import com.xl.moneydrops.pouch.PouchCommand;
import com.xl.moneydrops.pouch.PouchRecipe;
import com.xl.moneydrops.shop.ShopCommand;
import com.xl.moneydrops.shop.ShopListener;
import com.xl.moneydrops.shop.ShopManager;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.command.PluginCommand;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;

/**
 * Main plugin class for MoneyDrops.
 * 
 * Features:
 * - Money drops from mobs with configurable values
 * - Money pouches for auto-collection
 * - Lucky drops with bonus multipliers
 * - Shop system for spending money
 * - Death penalty system
 */
public class MoneyDropsPlugin extends JavaPlugin {

    private Economy economy;
    private ShopManager shopManager;
    private MoneyDropListener moneyDropListener;
    private PouchRecipe pouchRecipe;

    @Override
    public void onEnable() {
        // Save default config
        saveDefaultConfig();

        // Setup economy (Vault)
        if (!setupEconomy()) {
            getLogger().severe("Vault economy plugin not found! Disabling MoneyDrops.");
            getServer().getPluginManager().disablePlugin(this);
            return;
        }

        // Initialize MoneyUtils
        MoneyUtils.init(this);

        getLogger().info("MoneyDrops has been enabled!");
        getLogger().info("Features enabled:");
        logFeatureStatus();

        // Register event listeners
        registerListeners();

        // Register commands
        registerCommands();

        // Register recipes
        registerRecipes();
    }

    @Override
    public void onDisable() {
        // Unregister recipes
        if (pouchRecipe != null) {
            pouchRecipe.unregisterRecipe();
        }

        getLogger().info("MoneyDrops has been disabled!");
    }

    /**
     * Setup Vault economy provider.
     */
    private boolean setupEconomy() {
        if (getServer().getPluginManager().getPlugin("Vault") == null) {
            return false;
        }

        RegisteredServiceProvider<Economy> economyProvider = getServer().getServicesManager()
                .getRegistration(Economy.class);
        if (economyProvider != null) {
            economy = economyProvider.getProvider();
        }
        return economy != null;
    }

    /**
     * Log which features are enabled.
     */
    private void logFeatureStatus() {
        getLogger().info(
                "  - Money Pouch: " + (getConfig().getBoolean("features.money-pouch", true) ? "ENABLED" : "DISABLED"));
        getLogger().info(
                "  - Mob Scaling: " + (getConfig().getBoolean("features.mob-scaling", true) ? "ENABLED" : "DISABLED"));
        getLogger().info(
                "  - Lucky Drops: " + (getConfig().getBoolean("features.lucky-drops", true) ? "ENABLED" : "DISABLED"));
        getLogger().info("  - Shop: " + (getConfig().getBoolean("features.shop", true) ? "ENABLED" : "DISABLED"));
        getLogger().info("  - Death Penalty: "
                + (getConfig().getBoolean("features.death-penalty", true) ? "ENABLED" : "DISABLED"));
    }

    /**
     * Register all event listeners.
     */
    private void registerListeners() {
        // Core listeners
        DepositCommand depositCommand = new DepositCommand(this, economy);
        getServer().getPluginManager().registerEvents(new InventoryClickHandler(depositCommand), this);
        getServer().getPluginManager().registerEvents(new MoneyDepositListener(economy), this);

        // Money drop listener (with mob scaling and lucky drops)
        moneyDropListener = new MoneyDropListener(this);
        getServer().getPluginManager().registerEvents(moneyDropListener, this);

        // Money pouch listeners
        if (getConfig().getBoolean("features.money-pouch", true)) {
            getServer().getPluginManager().registerEvents(new MoneyPouchListener(this, economy), this);
        }

        // Shop listeners
        if (getConfig().getBoolean("features.shop", true)) {
            shopManager = new ShopManager(this, economy);
            getServer().getPluginManager().registerEvents(new ShopListener(this, shopManager), this);
        }

        // Death penalty listener
        if (getConfig().getBoolean("features.death-penalty", true)) {
            getServer().getPluginManager().registerEvents(new DeathPenaltyListener(this, economy), this);
        }
    }

    /**
     * Register all commands.
     */
    private void registerCommands() {
        // Main moneydrops command
        DepositCommand depositCommand = new DepositCommand(this, economy);
        PluginCommand moneydropsCmd = getCommand("moneydrops");
        if (moneydropsCmd != null) {
            moneydropsCmd.setExecutor(depositCommand);
        }

        // Pouch command - always register, command checks feature toggle internally
        PouchCommand pouchCommand = new PouchCommand(this, economy);
        PluginCommand pouchCmd = getCommand("pouch");
        if (pouchCmd != null) {
            pouchCmd.setExecutor(pouchCommand);
            pouchCmd.setTabCompleter(pouchCommand);
        }

        // Shop command - always register, command checks feature toggle internally
        if (shopManager == null) {
            shopManager = new ShopManager(this, economy);
        }
        ShopCommand shopCommand = new ShopCommand(this, shopManager);
        PluginCommand shopCmd = getCommand("shop");
        if (shopCmd != null) {
            shopCmd.setExecutor(shopCommand);
            shopCmd.setTabCompleter(shopCommand);
        }
    }

    /**
     * Register crafting recipes.
     */
    private void registerRecipes() {
        if (getConfig().getBoolean("features.money-pouch", true)) {
            pouchRecipe = new PouchRecipe(this);
            pouchRecipe.registerRecipe();
        }
    }

    /**
     * Reload the plugin configuration.
     */
    public void reloadPlugin() {
        reloadConfig();

        // Reload mob values
        if (moneyDropListener != null) {
            moneyDropListener.reload();
        }

        // Reload shop items
        if (shopManager != null) {
            shopManager.reload();
        }

        getLogger().info("Configuration reloaded!");
        logFeatureStatus();
    }

    /**
     * Get the Vault economy provider.
     */
    public Economy getEconomy() {
        return economy;
    }

    /**
     * Get the shop manager.
     */
    public ShopManager getShopManager() {
        return shopManager;
    }
}
