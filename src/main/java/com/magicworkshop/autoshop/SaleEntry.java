package com.magicworkshop.autoshop;

public final class SaleEntry {

    private final String key;
    private final ItemSpec item;
    private final double price;
    private final int amount;
    private final String permission;

    public SaleEntry(String key, ItemSpec item, double price, int amount, String permission) {
        this.key = key;
        this.item = item;
        this.price = price;
        this.amount = amount;
        this.permission = permission;
    }

    public String getKey() {
        return key;
    }

    public ItemSpec getItem() {
        return item;
    }

    public double getPrice() {
        return price;
    }

    public int getAmount() {
        return amount;
    }

    public String getPermission() {
        return permission;
    }
}
