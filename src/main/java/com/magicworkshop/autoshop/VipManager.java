package com.magicworkshop.autoshop;

import org.bukkit.entity.Player;

/**
 * VIP perks for acquisition shops. VIP status is permission based so it can
 * be granted by LuckPerms (or another permission plugin) without a hard
 * dependency on LuckPerms.
 */
public final class VipManager {

    private final AutoShopPlugin plugin;
    private boolean enabled;
    private String permission;
    private double dailyMoneyMultiplier;
    private double dailyItemsMultiplier;
    private double priceMultiplier;

    public VipManager(AutoShopPlugin plugin) {
        this.plugin = plugin;
        reload();
    }

    public void reload() {
        enabled = plugin.getConfig().getBoolean("settings.vip.enabled", true);
        permission = plugin.getConfig().getString("settings.vip.permission", "autoshop.vip");
        dailyMoneyMultiplier = Math.max(1.0D,
                plugin.getConfig().getDouble("settings.vip.daily-money-multiplier", 2.0D));
        dailyItemsMultiplier = Math.max(1.0D,
                plugin.getConfig().getDouble("settings.vip.daily-items-multiplier", 2.0D));
        priceMultiplier = Math.max(0.01D,
                plugin.getConfig().getDouble("settings.vip.price-multiplier", 1.0D));
    }

    public boolean isVip(Player player) {
        if (!enabled || player == null) {
            return false;
        }
        return permission == null || permission.isBlank() || player.hasPermission(permission);
    }

    public double dailyMoneyLimit(Player player, Shop shop) {
        double base = shop.getDailyMoney();
        if (base <= 0.0D) {
            return base;
        }
        return isVip(player) ? base * dailyMoneyMultiplier : base;
    }

    public int dailyItemsLimit(Player player, Shop shop) {
        int base = shop.getDailyItems();
        if (base <= 0) {
            return base;
        }
        if (!isVip(player)) {
            return base;
        }
        double multiplied = base * dailyItemsMultiplier;
        return multiplied >= Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) Math.floor(multiplied);
    }

    public double acquirePrice(Player player, AcquireEntry entry) {
        double base = entry.getPrice();
        if (base <= 0.0D || !isVip(player)) {
            return base;
        }
        return base * priceMultiplier;
    }

    public double getDailyMoneyMultiplier() {
        return dailyMoneyMultiplier;
    }

    public double getDailyItemsMultiplier() {
        return dailyItemsMultiplier;
    }

    public double getPriceMultiplier() {
        return priceMultiplier;
    }
}
