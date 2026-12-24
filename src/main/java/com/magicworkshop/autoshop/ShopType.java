package com.magicworkshop.autoshop;

import java.util.Locale;

public enum ShopType {
    ACQUIRE,
    SALE,
    COMMAND;

    public static ShopType parse(String raw) {
        if (raw == null) {
            return null;
        }
        String value = raw.trim().toUpperCase(Locale.ROOT);
        switch (value) {
            case "ACQUIRE":
            case "ACQUISITION":
            case "BUY_FROM_PLAYERS":
            case "BUYBACK":
            case "收购":
                return ACQUIRE;
            case "SALE":
            case "SELL":
            case "SELL_TO_PLAYERS":
            case "出售":
                return SALE;
            case "COMMAND":
            case "OPEN_COMMAND":
            case "COMMAND_SHOP":
            case "命令":
                return COMMAND;
            default:
                return null;
        }
    }
}
