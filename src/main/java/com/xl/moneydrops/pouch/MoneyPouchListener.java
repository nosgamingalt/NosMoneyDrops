package com.xl.moneydrops.pouch;

import com.xl.moneydrops.MoneyUtils;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;

import org.bukkit.Particle;
import org.bukkit.Sound;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Item;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityPickupItemEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;

/**
 * Event listener for money pouch functionality.
 * Handles auto-collection, right-click interaction, and GUI clicks.
 */
public class MoneyPouchListener implements Listener {

    private final JavaPlugin plugin;
    private final Economy economy;

    public MoneyPouchListener(JavaPlugin plugin, Economy economy) {
        this.plugin = plugin;
        this.economy = economy;

        // Start the radius collection task
        if (plugin.getConfig().getBoolean("features.money-pouch", true)) {
            startCollectionTask();
        }
    }

    /**
     * Start a repeating task to collect nearby money drops
     */
    private void startCollectionTask() {
        double radius = plugin.getConfig().getDouble("money-pouch.pickup-radius", 5.0);

        new BukkitRunnable() {
            @Override
            public void run() {
                for (Player player : Bukkit.getOnlinePlayers()) {
                    ItemStack pouch = findPouch(player);
                    if (pouch == null)
                        continue;

                    int pouchBalance = MoneyUtils.getPouchBalance(pouch);
                    int capacity = plugin.getConfig().getInt("money-pouch.capacity", 10000);

                    if (pouchBalance >= capacity)
                        continue; // Pouch is full

                    // Find nearby money items
                    for (Entity entity : player.getNearbyEntities(radius, radius, radius)) {
                        if (!(entity instanceof Item))
                            continue;

                        Item itemEntity = (Item) entity;
                        ItemStack item = itemEntity.getItemStack();

                        if (!MoneyUtils.isValidMoney(item))
                            continue;

                        int value = MoneyUtils.getMoneyValue(item);
                        int spaceLeft = capacity - pouchBalance;
                        int toCollect = Math.min(value, spaceLeft);

                        if (toCollect <= 0)
                            continue;

                        // Collect the money
                        if (toCollect >= value) {
                            itemEntity.remove();
                        } else {
                            item.setAmount(value - toCollect);
                        }

                        pouchBalance += toCollect;
                        MoneyUtils.setPouchBalance(pouch, pouchBalance);

                        // Visual feedback
                        player.spawnParticle(Particle.HAPPY_VILLAGER, itemEntity.getLocation(), 5);
                        player.playSound(player.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.5f, 1.5f);

                        String message = plugin.getConfig().getString("messages.pouch-collected",
                                "&e+${amount} collected by pouch");
                        player.sendMessage(
                                MoneyUtils.colorize(message.replace("${amount}", String.valueOf(toCollect))));

                        if (pouchBalance >= capacity) {
                            player.sendMessage(MoneyUtils.colorize(plugin.getConfig().getString("messages.pouch-full",
                                    "&cYour money pouch is full!")));
                            break;
                        }
                    }
                }
            }
        }.runTaskTimer(plugin, 20L, 10L); // Run every 0.5 seconds
    }

    /**
     * Handle item pickup - intercept money if player has pouch
     */
    @EventHandler(priority = EventPriority.HIGH)
    public void onItemPickup(EntityPickupItemEvent event) {
        if (!(event.getEntity() instanceof Player))
            return;
        if (!plugin.getConfig().getBoolean("features.money-pouch", true))
            return;

        Player player = (Player) event.getEntity();
        ItemStack item = event.getItem().getItemStack();

        if (!MoneyUtils.isValidMoney(item))
            return;

        ItemStack pouch = findPouch(player);
        if (pouch == null)
            return;

        int pouchBalance = MoneyUtils.getPouchBalance(pouch);
        int capacity = plugin.getConfig().getInt("money-pouch.capacity", 10000);

        if (pouchBalance >= capacity)
            return; // Let normal pickup happen

        int value = MoneyUtils.getMoneyValue(item);
        int spaceLeft = capacity - pouchBalance;
        int toCollect = Math.min(value, spaceLeft);

        if (toCollect > 0) {
            event.setCancelled(true);

            if (toCollect >= value) {
                event.getItem().remove();
            } else {
                item.setAmount(value - toCollect);
            }

            MoneyUtils.setPouchBalance(pouch, pouchBalance + toCollect);

            // Visual feedback
            player.spawnParticle(Particle.HAPPY_VILLAGER, event.getItem().getLocation(), 5);
            player.playSound(player.getLocation(), Sound.ENTITY_EXPERIENCE_ORB_PICKUP, 0.5f, 1.5f);

            String message = plugin.getConfig().getString("messages.pouch-collected",
                    "&e+${amount} collected by pouch");
            player.sendMessage(MoneyUtils.colorize(message.replace("${amount}", String.valueOf(toCollect))));

            if (pouchBalance + toCollect >= capacity) {
                player.sendMessage(MoneyUtils
                        .colorize(plugin.getConfig().getString("messages.pouch-full", "&cYour money pouch is full!")));
            }
        }
    }

    /**
     * Handle right-click on pouch
     */
    @EventHandler
    public void onPlayerInteract(PlayerInteractEvent event) {
        if (!plugin.getConfig().getBoolean("features.money-pouch", true))
            return;

        Player player = event.getPlayer();
        ItemStack item = player.getInventory().getItemInMainHand();

        if (!MoneyUtils.isMoneyPouch(item))
            return;

        if (event.getAction().name().contains("RIGHT")) {
            event.setCancelled(true);

            int balance = MoneyUtils.getPouchBalance(item);
            String message = plugin.getConfig().getString("messages.pouch-balance", "&6Pouch Balance: &a${amount}");
            player.sendMessage(MoneyUtils.colorize(message.replace("${amount}", String.valueOf(balance))));
            player.playSound(player.getLocation(), Sound.BLOCK_NOTE_BLOCK_PLING, 1, 1);
        }
    }

    /**
     * Handle pouch GUI clicks
     */
    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player))
            return;
        if (!event.getView().getTitle().equals("§6§lMoney Pouch"))
            return;

        event.setCancelled(true);

        Player player = (Player) event.getWhoClicked();
        ItemStack clicked = event.getCurrentItem();

        if (clicked == null || !clicked.hasItemMeta())
            return;

        String name = clicked.getItemMeta().getDisplayName();

        if (name.contains("Deposit All to Bank")) {
            player.closeInventory();
            // Execute deposit command logic
            ItemStack pouch = findPouch(player);
            if (pouch != null) {
                int balance = MoneyUtils.getPouchBalance(pouch);
                if (balance > 0) {
                    economy.depositPlayer(player, balance);
                    MoneyUtils.setPouchBalance(pouch, 0);
                    player.sendMessage("§aDeposited §e$" + balance + "§a from your pouch to your bank!");
                    player.playSound(player.getLocation(), Sound.ENTITY_PLAYER_LEVELUP, 1, 1);
                } else {
                    player.sendMessage("§cYour pouch is empty!");
                }
            }
        } else if (name.contains("Withdraw as Nuggets")) {
            player.closeInventory();
            ItemStack pouch = findPouch(player);
            if (pouch != null) {
                int balance = MoneyUtils.getPouchBalance(pouch);
                if (balance > 0) {
                    if (player.getInventory().firstEmpty() == -1) {
                        player.sendMessage("§cYour inventory is full!");
                        return;
                    }

                    int remaining = balance;
                    while (remaining > 0 && player.getInventory().firstEmpty() != -1) {
                        int toGive = Math.min(remaining, 64);
                        ItemStack nuggets = MoneyUtils.createMoneyItem(toGive);
                        player.getInventory().addItem(nuggets);
                        remaining -= toGive;
                    }

                    MoneyUtils.setPouchBalance(pouch, remaining);
                    player.sendMessage("§aWithdrew §e$" + (balance - remaining) + "§a as money nuggets!");
                    player.playSound(player.getLocation(), Sound.ENTITY_ITEM_PICKUP, 1, 1);
                } else {
                    player.sendMessage("§cYour pouch is empty!");
                }
            }
        }
    }

    /**
     * Find the money pouch in a player's inventory
     */
    private ItemStack findPouch(Player player) {
        for (ItemStack item : player.getInventory().getContents()) {
            if (MoneyUtils.isMoneyPouch(item)) {
                return item;
            }
        }
        return null;
    }
}
