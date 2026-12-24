package com.magicworkshop.autoshop.gui;

public final class ShopLayout {

    public static final int SIZE = 54;

    public static final int[] CONTENT_SLOTS = {
            10, 11, 12, 13, 14, 15, 16,
            19, 20, 21, 22, 23, 24, 25,
            28, 29, 30, 31, 32, 33, 34,
            37, 38, 39, 40, 41, 42, 43
    };

    public static final int[] ACQUIRE_INPUT_SLOTS = CONTENT_SLOTS;

    public static final int BACK_SLOT = 45;
    public static final int PREVIOUS_SLOT = 48;
    public static final int NEXT_SLOT = 50;
    public static final int CLOSE_SLOT = 53;

    public static final int ACQUIRE_HELP_SLOT = 0;
    public static final int ACQUIRE_RETURN_SLOT = 45;
    public static final int ACQUIRE_SELL_SLOT = 49;
    public static final int ACQUIRE_CLOSE_SLOT = 53;

    private static final boolean[] CONTENT_LOOKUP = new boolean[SIZE];

    static {
        for (int slot : CONTENT_SLOTS) {
            CONTENT_LOOKUP[slot] = true;
        }
    }

    private ShopLayout() {
    }

    public static boolean isContentSlot(int slot) {
        return slot >= 0 && slot < SIZE && CONTENT_LOOKUP[slot];
    }

    public static boolean isBorderSlot(int slot) {
        return slot >= 0 && slot < SIZE && !CONTENT_LOOKUP[slot];
    }
}
