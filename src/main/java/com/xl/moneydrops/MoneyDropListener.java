package com.xl.moneydrops;

import com.xl.moneydrops.lucky.LuckyDropHandler;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.*;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;

/**
 * Listener for mob death events.
 * Drops money based on mob type with support for:
 * - Configurable mob values
 * - Lucky drops with multipliers
 */
public class MoneyDropListener implements Listener {

    private final Random random = new Random();
    private final JavaPlugin plugin;
    private final LuckyDropHandler luckyDropHandler;
    private final Map<String, int[]> mobValues; // mob name -> [min, max]

    public MoneyDropListener(JavaPlugin plugin) {
        this.plugin = plugin;
        this.luckyDropHandler = new LuckyDropHandler(plugin);
        this.mobValues = new HashMap<>();
        loadMobValues();
    }

    /**
     * Load mob values from config.
     */
    public void loadMobValues() {
        mobValues.clear();

        if (!plugin.getConfig().getBoolean("features.mob-scaling", true)) {
            // Use default values if mob scaling is disabled
            loadDefaultValues();
            return;
        }

        ConfigurationSection valuesSection = plugin.getConfig().getConfigurationSection("mob-values");
        if (valuesSection == null) {
            loadDefaultValues();
            return;
        }

        // Load each category
        for (String category : valuesSection.getKeys(false)) {
            ConfigurationSection categorySection = valuesSection.getConfigurationSection(category);
            if (categorySection == null)
                continue;

            for (String mobName : categorySection.getKeys(false)) {
                ConfigurationSection mobSection = categorySection.getConfigurationSection(mobName);
                if (mobSection == null)
                    continue;

                int min = mobSection.getInt("min", 0);
                int max = mobSection.getInt("max", 10);
                mobValues.put(mobName.toLowerCase(), new int[] { min, max });
            }
        }

        plugin.getLogger().info("Loaded " + mobValues.size() + " mob value configurations!");
    }

    /**
     * Load default mob values.
     */
    private void loadDefaultValues() {
        // Passive
        mobValues.put("chicken", new int[] { 0, 10 });
        mobValues.put("rabbit", new int[] { 0, 10 });
        mobValues.put("cod", new int[] { 0, 10 });
        mobValues.put("salmon", new int[] { 0, 10 });
        mobValues.put("cow", new int[] { 0, 50 });
        mobValues.put("pig", new int[] { 0, 50 });
        mobValues.put("sheep", new int[] { 0, 50 });
        mobValues.put("horse", new int[] { 0, 50 });

        // Hostile
        mobValues.put("zombie", new int[] { 0, 20 });
        mobValues.put("skeleton", new int[] { 0, 20 });
        mobValues.put("spider", new int[] { 0, 20 });
        mobValues.put("creeper", new int[] { 0, 20 });
        mobValues.put("enderman", new int[] { 0, 20 });
        mobValues.put("slime", new int[] { 0, 20 });
        mobValues.put("ghast", new int[] { 0, 20 });
        mobValues.put("phantom", new int[] { 0, 20 });
    }

    @EventHandler
    public void onMobDeath(EntityDeathEvent event) {
        LivingEntity entity = event.getEntity();
        Player killer = entity.getKiller();

        // Ignore if no killer or if entity is a player
        if (killer == null || entity instanceof Player)
            return;

        // Get mob type name
        String mobName = entity.getType().name().toLowerCase();

        // Get value range for this mob
        int[] range = mobValues.get(mobName);

        // If not configured, check for generic categories
        if (range == null) {
            range = getGenericRange(entity);
        }

        if (range == null) {
            return; // Mob not configured for drops
        }

        int min = range[0];
        int max = range[1];

        // Calculate base amount
        int baseAmount;
        if (max <= min) {
            baseAmount = min;
        } else {
            baseAmount = min + random.nextInt(max - min + 1);
        }

        if (baseAmount <= 0)
            return;

        int finalAmount = baseAmount;
        boolean isLucky = false;

        // Check for lucky drop
        if (luckyDropHandler.isLuckyDrop()) {
            finalAmount = luckyDropHandler.applyMultiplier(baseAmount);
            isLucky = true;
        }

        // Send message
        if (isLucky) {
            luckyDropHandler.sendLuckyEffects(killer, finalAmount);
        } else {
            String message = plugin.getConfig().getString("messages.money-earned", "&6You earned &a${amount}&6!");
            message = message.replace("${amount}", "$" + finalAmount);
            killer.sendMessage(MoneyUtils.colorize(message));
        }

        // Drop money items
        int dropped = 0;
        while (dropped < finalAmount) {
            int toDrop = Math.min(finalAmount - dropped, 64);
            ItemStack drop = MoneyUtils.createMoneyItem(toDrop);
            entity.getWorld().dropItemNaturally(entity.getLocation(), drop);
            dropped += toDrop;
        }
    }

    /**
     * Get range for mobs that aren't specifically configured.
     * Uses entity type categories.
     */
    private int[] getGenericRange(LivingEntity entity) {
        // Check monster type
        if (entity instanceof Monster || entity instanceof Slime || entity instanceof Ghast
                || entity instanceof Phantom) {
            return new int[] { 5, 20 }; // Default hostile
        }

        // Check passive animals
        if (entity instanceof Animals) {
            return new int[] { 1, 15 }; // Default passive
        }

        // Check water creatures
        if (entity instanceof WaterMob) {
            return new int[] { 1, 10 }; // Default water
        }

        // Check ambient
        if (entity instanceof Ambient) {
            return new int[] { 1, 5 }; // Default ambient
        }

        return null; // Unknown mob type
    }

    /**
     * Reload mob values from config.
     */
    public void reload() {
        loadMobValues();
    }
}
