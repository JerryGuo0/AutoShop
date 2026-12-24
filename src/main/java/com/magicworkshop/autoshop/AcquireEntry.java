package com.magicworkshop.autoshop;

public final class AcquireEntry {

    private final String key;
    private final ItemSpec item;
    private final double price;
    private final int dailyLimit;

    public AcquireEntry(String key, ItemSpec item, double price, int dailyLimit) {
        this.key = key;
        this.item = item;
        this.price = price;
        this.dailyLimit = dailyLimit;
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

    /**
     * -1 means use the shop-level item default; 0 means no per-item cap.
     */
    public int getDailyLimit() {
        return dailyLimit;
    }
}
