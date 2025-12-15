package com.xl.moneydrops;

import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;

public class InventoryClickHandler implements Listener {
    private final DepositCommand depositCommand;

    public InventoryClickHandler(DepositCommand depositCommand) {
        this.depositCommand = depositCommand;
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        depositCommand.handleClick(event);
    }
}
