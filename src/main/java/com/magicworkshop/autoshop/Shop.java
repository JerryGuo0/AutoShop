package com.magicworkshop.autoshop;

import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class Shop {

    private final String id;
    private final ShopType type;
    private final String title;
    private final ItemSpec icon;
    private final String permission;
    private final double dailyMoney;
    private final int dailyItems;
    private final int defaultItemDaily;
    private final List<AcquireEntry> acquireEntries;
    private final List<SaleEntry> saleEntries;
    private final List<ShopButton> buttons;
    private final String backCommand;
    private final String openCommand;

    public Shop(String id, ShopType type, String title, ItemSpec icon, String permission,
                double dailyMoney, int dailyItems, int defaultItemDaily,
                List<AcquireEntry> acquireEntries, List<SaleEntry> saleEntries, List<ShopButton> buttons,
                String backCommand, String openCommand) {
        this.id = id;
        this.type = type;
        this.title = title;
        this.icon = icon;
        this.permission = permission;
        this.dailyMoney = dailyMoney;
        this.dailyItems = dailyItems;
        this.defaultItemDaily = defaultItemDaily;
        this.acquireEntries = new ArrayList<>(acquireEntries);
        this.saleEntries = new ArrayList<>(saleEntries);
        this.buttons = buttons == null ? new ArrayList<>() : new ArrayList<>(buttons);
        this.backCommand = backCommand == null || backCommand.isBlank()
                ? null
                : (backCommand.startsWith("/") ? backCommand.substring(1) : backCommand);
        this.openCommand = openCommand == null || openCommand.isBlank()
                ? null
                : (openCommand.startsWith("/") ? openCommand.substring(1) : openCommand);
    }

    public String getId() {
        return id;
    }

    public ShopType getType() {
        return type;
    }

    public String getTitle() {
        return title;
    }

    public ItemSpec getIcon() {
        return icon;
    }

    public String getPermission() {
        return permission;
    }

    public double getDailyMoney() {
        return dailyMoney;
    }

    public int getDailyItems() {
        return dailyItems;
    }

    public int getDefaultItemDaily() {
        return defaultItemDaily;
    }

    public List<AcquireEntry> getAcquireEntries() {
        return Collections.unmodifiableList(acquireEntries);
    }

    public List<SaleEntry> getSaleEntries() {
        return Collections.unmodifiableList(saleEntries);
    }

    public List<ShopButton> getButtons() {
        return Collections.unmodifiableList(buttons);
    }

    public String getBackCommand() {
        return backCommand;
    }

    public String getOpenCommand() {
        return openCommand;
    }

    public ShopButton findButton(int slot) {
        for (ShopButton button : buttons) {
            if (button.getSlot() == slot) {
                return button;
            }
        }
        return null;
    }

    public boolean canUse(Player player) {
        return player != null && (permission == null || permission.isEmpty() || player.hasPermission(permission));
    }

    /**
     * Custom item entries are checked before vanilla entries so a configured
     * CraftEngine item is not accidentally matched as a vanilla material.
     */
    public AcquireEntry findAcquireEntry(ItemStack itemStack) {
        for (AcquireEntry entry : acquireEntries) {
            if (!entry.getItem().isVanilla() && entry.getItem().matches(itemStack)) {
                return entry;
            }
        }
        for (AcquireEntry entry : acquireEntries) {
            if (entry.getItem().isVanilla() && entry.getItem().matches(itemStack)) {
                return entry;
            }
        }
        return null;
    }
}
