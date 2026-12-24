package com.magicworkshop.autoshop;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandMap;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Registers the per-shop open commands declared in config.yml.
 * Command names are configuration, so /autoshop itself remains the admin
 * entry point while /seedshop, /fishinggear etc. are ordinary player commands.
 */
public final class ShopCommandRegistrar {

    private final AutoShopPlugin plugin;
    private final Map<String, Command> registered = new LinkedHashMap<>();

    public ShopCommandRegistrar(AutoShopPlugin plugin) {
        this.plugin = plugin;
    }

    public void reload() {
        unregister();
        ConfigurationSection section = plugin.getConfig().getConfigurationSection("open-commands");
        if (section == null) {
            return;
        }
        CommandMap commandMap = Bukkit.getServer().getCommandMap();
        for (String rawName : section.getKeys(false)) {
            String shopId = section.getString(rawName);
            if (shopId == null || shopId.isBlank()) {
                plugin.getLogger().warning("open-commands entry '" + rawName + "' has no shop id; skipped.");
                continue;
            }
            if (plugin.getShopManager().getShop(shopId) == null) {
                plugin.getLogger().warning("open-commands entry '" + rawName + "' points to unknown shop '" + shopId + "'.");
                continue;
            }
            String name = rawName.toLowerCase(Locale.ROOT);
            if (!name.matches("[a-z0-9_-]+")) {
                plugin.getLogger().warning("open-commands name '" + rawName + "' is not a valid command name; skipped.");
                continue;
            }
            if (commandMap.getCommand(name) != null) {
                plugin.getLogger().warning("open-commands name '" + name + "' is already taken; skipped.");
                continue;
            }
            Command command = new OpenShopCommand(name, shopId);
            if (!commandMap.register("autoshop", command)) {
                plugin.getLogger().warning("Could not register open-commands name '" + name + "'.");
                continue;
            }
            registered.put(name, command);
        }
        if (!registered.isEmpty()) {
            plugin.getLogger().info("Registered " + registered.size() + " open commands: " + String.join(", ", registered.keySet()));
        }
    }

    public void unregister() {
        if (registered.isEmpty()) {
            return;
        }
        CommandMap commandMap = Bukkit.getServer().getCommandMap();
        Map<String, Command> known = commandMap.getKnownCommands();
        for (String name : registered.keySet()) {
            known.remove(name);
            known.remove("autoshop:" + name);
        }
        registered.clear();
    }

    private final class OpenShopCommand extends Command {

        private final String shopId;

        private OpenShopCommand(String name, String shopId) {
            super(name);
            this.shopId = shopId;
            setDescription("Open the AutoShop shop " + shopId);
            setUsage("/" + name);
        }

        @Override
        public boolean execute(CommandSender sender, String label, String[] args) {
            if (!(sender instanceof Player player)) {
                plugin.getMessages().send(sender, "command-usage", Map.of());
                return true;
            }
            if (!player.hasPermission("autoshop.use") && !player.hasPermission("autoshop.admin")) {
                plugin.getMessages().send(player, "no-permission", Map.of());
                return true;
            }
            Shop shop = plugin.getShopManager().getShop(shopId);
            if (shop == null) {
                plugin.getMessages().send(player, "shop-not-found", Map.of("shop", shopId));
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
        public java.util.List<String> tabComplete(CommandSender sender, String alias, String[] args) {
            return Collections.emptyList();
        }
    }
}
