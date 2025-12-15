package com.xl.moneydrops.lucky;

import com.xl.moneydrops.MoneyUtils;
import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.Random;

/**
 * Handles lucky drop mechanics.
 * Provides chance-based bonus multipliers on mob kills.
 */
public class LuckyDropHandler {

    private final JavaPlugin plugin;
    private final Random random;

    public LuckyDropHandler(JavaPlugin plugin) {
        this.plugin = plugin;
        this.random = new Random();
    }

    /**
     * Check if this kill should be a lucky drop.
     * 
     * @return true if this is a lucky drop
     */
    public boolean isLuckyDrop() {
        if (!plugin.getConfig().getBoolean("features.lucky-drops", true)) {
            return false;
        }

        double chance = plugin.getConfig().getDouble("lucky-drops.chance", 5.0);
        return random.nextDouble() * 100 < chance;
    }

    /**
     * Get the lucky drop multiplier.
     * 
     * @return The multiplier from config
     */
    public double getMultiplier() {
        return plugin.getConfig().getDouble("lucky-drops.multiplier", 3.0);
    }

    /**
     * Apply lucky drop multiplier to base amount.
     * 
     * @param baseAmount The original drop amount
     * @return The multiplied amount
     */
    public int applyMultiplier(int baseAmount) {
        double multiplier = getMultiplier();
        return (int) Math.ceil(baseAmount * multiplier);
    }

    /**
     * Send lucky drop effects and message to player.
     * 
     * @param player The player who got the lucky drop
     * @param amount The total amount dropped
     */
    public void sendLuckyEffects(Player player, int amount) {
        // Play sound
        String soundName = plugin.getConfig().getString("lucky-drops.sound", "ENTITY_PLAYER_LEVELUP");
        try {
            Sound sound = Sound.valueOf(soundName);
            player.playSound(player.getLocation(), sound, 1, 1);
        } catch (IllegalArgumentException e) {
            player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1, 1);
        }

        // Spawn particles
        if (plugin.getConfig().getBoolean("lucky-drops.particles", true)) {
            player.getWorld().spawnParticle(
                    Particle.TOTEM_OF_UNDYING,
                    player.getLocation().add(0, 1, 0),
                    30,
                    0.5, 0.5, 0.5,
                    0.1);
            player.getWorld().spawnParticle(
                    Particle.HAPPY_VILLAGER,
                    player.getLocation().add(0, 1, 0),
                    20,
                    0.5, 0.5, 0.5,
                    0);
        }

        // Send message
        String message = plugin.getConfig().getString("lucky-drops.message",
                "&6&l★ LUCKY DROP! &eYou got &a${amount}&e!");
        message = message.replace("${amount}", "$" + amount);
        player.sendMessage(MoneyUtils.colorize(message));
    }
}
