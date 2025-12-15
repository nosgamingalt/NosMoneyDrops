package com.xl.moneydrops.shop;

import com.xl.moneydrops.MoneyUtils;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.ArrayList;
import java.util.List;

/**
 * Command handler for shop operations.
 * Commands: /shop, /shop reload
 */
public class ShopCommand implements CommandExecutor, TabCompleter {

    private final JavaPlugin plugin;
    private final ShopManager shopManager;

    public ShopCommand(JavaPlugin plugin, ShopManager shopManager) {
        this.plugin = plugin;
        this.shopManager = shopManager;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length > 0 && args[0].equalsIgnoreCase("reload")) {
            if (!sender.hasPermission("moneydrops.admin")) {
                sender.sendMessage(MoneyUtils
                        .colorize(plugin.getConfig().getString("messages.no-permission", "&cNo permission!")));
                return true;
            }

            plugin.reloadConfig();
            shopManager.reload();
            sender.sendMessage(MoneyUtils
                    .colorize(plugin.getConfig().getString("messages.reload-success", "&aConfiguration reloaded!")));
            return true;
        }

        if (!(sender instanceof Player)) {
            sender.sendMessage("§cOnly players can use this command!");
            return true;
        }

        Player player = (Player) sender;

        if (!plugin.getConfig().getBoolean("features.shop", true)) {
            player.sendMessage(MoneyUtils.colorize(
                    plugin.getConfig().getString("messages.feature-disabled", "&cThis feature is disabled.")));
            return true;
        }

        shopManager.openShop(player);
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> completions = new ArrayList<>();

        if (args.length == 1 && sender.hasPermission("moneydrops.admin")) {
            if ("reload".startsWith(args[0].toLowerCase())) {
                completions.add("reload");
            }
        }

        return completions;
    }
}
