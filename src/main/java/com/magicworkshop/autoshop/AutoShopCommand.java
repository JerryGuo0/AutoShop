package com.magicworkshop.autoshop;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public final class AutoShopCommand implements CommandExecutor, TabCompleter {

    private final AutoShopPlugin plugin;

    public AutoShopCommand(AutoShopPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length > 0 && args[0].equalsIgnoreCase("reload")) {
            if (!sender.hasPermission("autoshop.admin")) {
                plugin.getMessages().send(sender, "no-permission", Map.of());
                return true;
            }
            try {
                plugin.reloadAll();
                plugin.getMessages().send(sender, "reload-success",
                        Map.of("count", String.valueOf(plugin.getShopManager().count())));
            } catch (Throwable throwable) {
                plugin.getLogger().warning("Reload failed: " + throwable);
                plugin.getMessages().send(sender, "reload-failure", Map.of());
            }
            return true;
        }

        if (!(sender instanceof Player player)) {
            plugin.getMessages().send(sender, "command-usage", Map.of());
            return true;
        }
        if (!player.hasPermission("autoshop.use") && !player.hasPermission("autoshop.admin")) {
            plugin.getMessages().send(player, "no-permission", Map.of());
            return true;
        }

        if (args.length == 0) {
            plugin.getGuiManager().openShopList(player, 0);
            return true;
        }

        if (args.length >= 2 && args[0].equalsIgnoreCase("prices")) {
            Shop shop = plugin.getShopManager().getShop(args[1]);
            if (shop == null) {
                plugin.getMessages().send(player, "shop-not-found", Map.of("shop", args[1]));
                return true;
            }
            if (shop.getType() != ShopType.ACQUIRE) {
                plugin.getMessages().send(player, "price-command-only-acquire", Map.of("shop", shop.getTitle()));
                return true;
            }
            if (!shop.canUse(player)) {
                plugin.getMessages().send(player, "no-permission", Map.of());
                return true;
            }
            plugin.getGuiManager().openPriceList(player, shop, 0);
            return true;
        }

        Shop shop = plugin.getShopManager().getShop(args[0]);
        if (shop == null) {
            plugin.getMessages().send(player, "shop-not-found", Map.of("shop", args[0]));
            return true;
        }
        if (!shop.canUse(player)) {
            plugin.getMessages().send(player, "no-permission", Map.of());
            return true;
        }
        plugin.getGuiManager().openShop(player, shop);
        return true;
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> result = new ArrayList<>();
        if (args.length == 1) {
            String prefix = args[0].toLowerCase(Locale.ROOT);
            if ("reload".startsWith(prefix)) {
                result.add("reload");
            }
            if ("prices".startsWith(prefix)) {
                result.add("prices");
            }
            for (Shop shop : plugin.getShopManager().getShops()) {
                if (shop.getId().toLowerCase(Locale.ROOT).startsWith(prefix)) {
                    result.add(shop.getId());
                }
            }
        } else if (args.length == 2 && args[0].equalsIgnoreCase("prices")) {
            String prefix = args[1].toLowerCase(Locale.ROOT);
            for (Shop shop : plugin.getShopManager().getShops()) {
                if (shop.getType() == ShopType.ACQUIRE && shop.getId().toLowerCase(Locale.ROOT).startsWith(prefix)) {
                    result.add(shop.getId());
                }
            }
        }
        return result;
    }
}
