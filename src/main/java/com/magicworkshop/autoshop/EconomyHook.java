package com.magicworkshop.autoshop;

import net.milkbowl.vault.economy.Economy;
import net.milkbowl.vault.economy.EconomyResponse;
import org.bukkit.OfflinePlayer;
import org.bukkit.plugin.RegisteredServiceProvider;

import java.util.Locale;

public final class EconomyHook {

    private final AutoShopPlugin plugin;
    private Economy economy;

    public EconomyHook(AutoShopPlugin plugin) {
        this.plugin = plugin;
    }

    public void setup() {
        RegisteredServiceProvider<Economy> provider = plugin.getServer().getServicesManager().getRegistration(Economy.class);
        economy = provider == null ? null : provider.getProvider();
        if (economy == null) {
            plugin.getLogger().warning("Vault economy provider not found. Shops will open but transactions will fail.");
        }
    }

    public boolean isReady() {
        return economy != null;
    }

    public boolean deposit(OfflinePlayer player, double amount) {
        if (economy == null || player == null || amount <= 0) {
            return false;
        }
        EconomyResponse response = economy.depositPlayer(player, amount);
        return response != null && response.transactionSuccess();
    }

    public boolean withdraw(OfflinePlayer player, double amount) {
        if (economy == null || player == null || amount < 0) {
            return false;
        }
        if (amount == 0) {
            return true;
        }
        EconomyResponse response = economy.withdrawPlayer(player, amount);
        return response != null && response.transactionSuccess();
    }

    public double balance(OfflinePlayer player) {
        if (economy == null || player == null) {
            return 0;
        }
        return economy.getBalance(player);
    }

    public String format(double amount) {
        return String.format(Locale.US, "%.2f", amount);
    }
}
