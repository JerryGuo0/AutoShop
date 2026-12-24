package com.magicworkshop.autoshop;

import com.magicworkshop.autoshop.gui.GuiManager;
import com.magicworkshop.autoshop.gui.ShopHolder;
import com.magicworkshop.autoshop.gui.ShopListener;
import org.bukkit.Bukkit;
import org.bukkit.command.PluginCommand;
import org.bukkit.entity.Player;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.plugin.java.JavaPlugin;

public final class AutoShopPlugin extends JavaPlugin {

    private static AutoShopPlugin instance;

    private EconomyHook economyHook;
    private Messages messages;
    private LimitManager limitManager;
    private VipManager vipManager;
    private ShopManager shopManager;
    private GuiManager guiManager;
    private ShopService shopService;
    private ShopCommandRegistrar commandRegistrar;

    public static AutoShopPlugin getInstance() {
        return instance;
    }

    @Override
    public void onEnable() {
        instance = this;
        saveDefaultConfig();
        if (!getDataFolder().exists()) {
            getDataFolder().mkdirs();
        }
        if (!new java.io.File(getDataFolder(), "messages.yml").exists()) {
            saveResource("messages.yml", false);
        }

        CustomItemHooks.init();
        economyHook = new EconomyHook(this);
        economyHook.setup();
        messages = new Messages(this);
        limitManager = new LimitManager(this);
        limitManager.load();
        vipManager = new VipManager(this);
        shopManager = new ShopManager(this);
        shopManager.reload();
        guiManager = new GuiManager(this);
        shopService = new ShopService(this);

        PluginCommand command = getCommand("autoshop");
        if (command != null) {
            AutoShopCommand executor = new AutoShopCommand(this);
            command.setExecutor(executor);
            command.setTabCompleter(executor);
        }
        commandRegistrar = new ShopCommandRegistrar(this);
        commandRegistrar.reload();
        getServer().getPluginManager().registerEvents(new ShopListener(this), this);
        getLogger().info("AutoShop enabled with " + shopManager.count() + " shops.");
        // CraftEngine/CustomFishing expose their item registries shortly after
        // plugin enable. Reload once after startup so custom items are not
        // skipped on the first boot, and register commands after that reload.
        getServer().getScheduler().runTaskLater(this, this::reloadAll, 100L);
    }

    @Override
    public void onDisable() {
        if (commandRegistrar != null) {
            commandRegistrar.unregister();
        }
        if (shopService != null) {
            for (Player player : Bukkit.getOnlinePlayers()) {
                InventoryHolder holder = player.getOpenInventory().getTopInventory().getHolder();
                if (holder instanceof ShopHolder shopHolder && shopHolder.getKind() == ShopHolder.Kind.ACQUIRE) {
                    shopService.returnDeposited(player, shopHolder);
                    player.closeInventory();
                }
            }
        }
        if (limitManager != null) {
            limitManager.save();
        }
    }

    public void reloadAll() {
        reloadConfig();
        messages.reload();
        CustomItemHooks.init();
        if (vipManager != null) {
            vipManager.reload();
        }
        shopManager.reload();
        if (commandRegistrar != null) {
            commandRegistrar.reload();
        }
    }

    public EconomyHook getEconomyHook() {
        return economyHook;
    }

    public Messages getMessages() {
        return messages;
    }

    public LimitManager getLimitManager() {
        return limitManager;
    }

    public VipManager getVipManager() {
        return vipManager;
    }

    public ShopManager getShopManager() {
        return shopManager;
    }

    public GuiManager getGuiManager() {
        return guiManager;
    }

    public ShopService getShopService() {
        return shopService;
    }
}
