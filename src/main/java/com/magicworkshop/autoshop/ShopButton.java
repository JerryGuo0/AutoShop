package com.magicworkshop.autoshop;

import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

/** An extra clickable command button shown in a sale shop GUI. */
public final class ShopButton {

    private final int slot;
    private final ItemSpec icon;
    private final String command;

    public ShopButton(int slot, ItemSpec icon, String command) {
        this.slot = slot;
        this.icon = icon;
        this.command = command == null ? "" : command.startsWith("/") ? command.substring(1) : command;
    }

    public int getSlot() {
        return slot;
    }

    public ItemSpec getIcon() {
        return icon;
    }

    public String getCommand() {
        return command;
    }

    public ItemStack create(Player player) {
        return icon == null ? null : icon.create(player);
    }
}
