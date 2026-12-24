package com.magicworkshop.autoshop.gui;

import com.magicworkshop.autoshop.AcquireEntry;
import com.magicworkshop.autoshop.SaleEntry;
import com.magicworkshop.autoshop.Shop;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

import java.util.HashMap;
import java.util.Map;

public final class ShopHolder implements InventoryHolder {

    public enum Kind {
        SHOP_LIST,
        ACQUIRE,
        SALE,
        PRICE_LIST
    }

    private final Kind kind;
    private final Shop shop;
    private final int page;
    private final Map<Integer, Shop> shopSlots = new HashMap<>();
    private final Map<Integer, SaleEntry> saleSlots = new HashMap<>();
    private final Map<Integer, AcquireEntry> acquireSlots = new HashMap<>();
    private Inventory inventory;
    private boolean processed;
    private boolean selling;

    public ShopHolder(Kind kind, Shop shop, int page) {
        this.kind = kind;
        this.shop = shop;
        this.page = page;
    }

    public Kind getKind() {
        return kind;
    }

    public Shop getShop() {
        return shop;
    }

    public int getPage() {
        return page;
    }

    public Map<Integer, Shop> getShopSlots() {
        return shopSlots;
    }

    public Map<Integer, SaleEntry> getSaleSlots() {
        return saleSlots;
    }

    public Map<Integer, AcquireEntry> getAcquireSlots() {
        return acquireSlots;
    }

    public boolean isProcessed() {
        return processed;
    }

    public void setProcessed(boolean processed) {
        this.processed = processed;
    }

    public boolean isSelling() {
        return selling;
    }

    public void setSelling(boolean selling) {
        this.selling = selling;
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }

    public void setInventory(Inventory inventory) {
        this.inventory = inventory;
    }
}
