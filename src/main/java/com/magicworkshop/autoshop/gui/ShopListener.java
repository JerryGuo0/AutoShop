package com.magicworkshop.autoshop.gui;

import com.magicworkshop.autoshop.AutoShopPlugin;
import com.magicworkshop.autoshop.SaleEntry;
import com.magicworkshop.autoshop.Shop;
import com.magicworkshop.autoshop.ShopButton;
import com.magicworkshop.autoshop.ShopService;
import com.magicworkshop.autoshop.ShopType;
import org.bukkit.Bukkit;
import org.bukkit.Sound;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;

public final class ShopListener implements Listener {

    private final AutoShopPlugin plugin;

    public ShopListener(AutoShopPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        InventoryHolder rawHolder = event.getView().getTopInventory().getHolder();
        if (!(rawHolder instanceof ShopHolder holder)) {
            return;
        }
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        Inventory top = event.getView().getTopInventory();
        Inventory clicked = event.getClickedInventory();
        boolean topClicked = clicked != null && clicked.equals(top);
        int rawSlot = event.getRawSlot();

        if (topClicked) {
            playClickSound(player);
        }

        if (holder.getKind() == ShopHolder.Kind.ACQUIRE) {
            if (topClicked) {
                if (ShopLayout.isContentSlot(rawSlot)) {
                    refreshPreviewLater(player, holder);
                    return;
                }
                event.setCancelled(true);
                if (rawSlot == ShopLayout.ACQUIRE_RETURN_SLOT) {
                    // Return the deposited items first, then replace the window in
                    // the same tick. Doing closeInventory() followed by a delayed
                    // open leaves a one-tick blank screen (visible as a flash).
                    plugin.getShopService().returnDeposited(player, holder);
                    plugin.getGuiManager().openShopList(player, 0);
                } else if (rawSlot == ShopLayout.ACQUIRE_CLOSE_SLOT) {
                    player.closeInventory();
                } else if (rawSlot == ShopLayout.ACQUIRE_SELL_SLOT) {
                    plugin.getShopService().sell(player, holder.getShop(), holder);
                    refreshPreviewLater(player, holder);
                }
                // ACQUIRE_HELP_SLOT is informational only.
            } else {
                // Refresh after any player-inventory interaction too; double-click
                // can move matching stacks between the player inventory and the
                // input area without a separate top-inventory click.
                refreshPreviewLater(player, holder);
            }
            return;
        }

        if (!topClicked) {
            return;
        }
        event.setCancelled(true);

        switch (holder.getKind()) {
            case SHOP_LIST:
                handleShopListClick(player, holder, rawSlot, event.getClick().isRightClick());
                break;
            case SALE:
                handleSaleClick(player, holder, rawSlot, event.getClick());
                break;
            case PRICE_LIST:
                handlePriceListClick(player, holder, rawSlot);
                break;
            default:
                break;
        }
    }

    private void handleShopListClick(Player player, ShopHolder holder, int slot, boolean rightClick) {
        Shop shop = holder.getShopSlots().get(slot);
        if (shop != null) {
            if (rightClick && shop.getType() == ShopType.ACQUIRE) {
                Bukkit.getScheduler().runTask(plugin, () -> {
                    if (player.isOnline()) {
                        plugin.getGuiManager().openPriceList(player, shop, 0);
                    }
                });
            } else {
                Bukkit.getScheduler().runTask(plugin, () -> {
                    if (player.isOnline()) {
                        plugin.getGuiManager().openShop(player, shop);
                    }
                });
            }
            return;
        }
        if (slot == ShopLayout.PREVIOUS_SLOT && holder.getPage() > 0) {
            openShopListLater(player, holder.getPage() - 1);
        } else if (slot == ShopLayout.NEXT_SLOT) {
            openShopListLater(player, holder.getPage() + 1);
        } else if (slot == ShopLayout.CLOSE_SLOT) {
            player.closeInventory();
        }
    }

    private void handleSaleClick(Player player, ShopHolder holder, int slot, ClickType click) {
        Shop shop = holder.getShop();
        if (shop != null) {
            ShopButton button = shop.findButton(slot);
            if (button != null && !button.getCommand().isBlank()) {
                String command = button.getCommand();
                Bukkit.getScheduler().runTask(plugin, () -> {
                    if (player.isOnline()) {
                        player.performCommand(command);
                    }
                });
                return;
            }
        }
        SaleEntry entry = holder.getSaleSlots().get(slot);
        if (entry != null) {
            switch (click) {
                case LEFT:
                    plugin.getShopService().buy(player, holder.getShop(), entry, ShopService.BuyMode.ONE);
                    break;
                case RIGHT:
                    plugin.getShopService().buy(player, holder.getShop(), entry, ShopService.BuyMode.STACK);
                    break;
                case SHIFT_LEFT:
                    plugin.getShopService().buy(player, holder.getShop(), entry, ShopService.BuyMode.FILL);
                    break;
                default:
                    break;
            }
            return;
        }
        if (slot == ShopLayout.BACK_SLOT) {
            String backCommand = holder.getShop() == null ? null : holder.getShop().getBackCommand();
            if (backCommand != null && !backCommand.isBlank()) {
                Bukkit.getScheduler().runTask(plugin, () -> {
                    if (player.isOnline()) {
                        player.performCommand(backCommand);
                    }
                });
            } else {
                openShopListLater(player, 0);
            }
        } else if (slot == ShopLayout.PREVIOUS_SLOT && holder.getPage() > 0) {
            openSaleLater(player, holder.getShop(), holder.getPage() - 1);
        } else if (slot == ShopLayout.NEXT_SLOT) {
            openSaleLater(player, holder.getShop(), holder.getPage() + 1);
        } else if (slot == ShopLayout.CLOSE_SLOT) {
            player.closeInventory();
        }
    }

    private void handlePriceListClick(Player player, ShopHolder holder, int slot) {
        if (slot == ShopLayout.BACK_SLOT) {
            openShopListLater(player, 0);
        } else if (slot == ShopLayout.PREVIOUS_SLOT && holder.getPage() > 0) {
            openPriceListLater(player, holder.getShop(), holder.getPage() - 1);
        } else if (slot == ShopLayout.NEXT_SLOT) {
            openPriceListLater(player, holder.getShop(), holder.getPage() + 1);
        } else if (slot == ShopLayout.CLOSE_SLOT) {
            player.closeInventory();
        }
    }

    private void refreshPreviewLater(Player player, ShopHolder holder) {
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (!player.isOnline() || holder.isProcessed()) {
                return;
            }
            if (player.getOpenInventory().getTopInventory().getHolder() != holder) {
                return;
            }
            plugin.getGuiManager().refreshAcquisitionPreview(player, holder);
        });
    }

    private void openShopListLater(Player player, int page) {
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (player.isOnline()) {
                plugin.getGuiManager().openShopList(player, page);
            }
        });
    }

    private void openSaleLater(Player player, Shop shop, int page) {
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (player.isOnline()) {
                plugin.getGuiManager().openSale(player, shop, page);
            }
        });
    }

    private void openPriceListLater(Player player, Shop shop, int page) {
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (player.isOnline()) {
                plugin.getGuiManager().openPriceList(player, shop, page);
            }
        });
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        InventoryHolder rawHolder = event.getView().getTopInventory().getHolder();
        if (!(rawHolder instanceof ShopHolder holder)) {
            return;
        }
        Inventory top = event.getView().getTopInventory();
        if (holder.getKind() == ShopHolder.Kind.ACQUIRE) {
            for (int rawSlot : event.getRawSlots()) {
                if (rawSlot >= 0 && rawSlot < top.getSize() && !ShopLayout.isContentSlot(rawSlot)) {
                    event.setCancelled(true);
                    return;
                }
            }
            if (event.getWhoClicked() instanceof Player player) {
                refreshPreviewLater(player, holder);
            }
            return;
        }
        for (int rawSlot : event.getRawSlots()) {
            if (rawSlot >= 0 && rawSlot < top.getSize()) {
                event.setCancelled(true);
                return;
            }
        }
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        InventoryHolder holder = event.getView().getTopInventory().getHolder();
        if (holder instanceof ShopHolder shopHolder && shopHolder.getKind() == ShopHolder.Kind.ACQUIRE) {
            if (event.getPlayer() instanceof Player player) {
                plugin.getShopService().returnDeposited(player, shopHolder);
            }
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        InventoryHolder holder = event.getPlayer().getOpenInventory().getTopInventory().getHolder();
        if (holder instanceof ShopHolder shopHolder && shopHolder.getKind() == ShopHolder.Kind.ACQUIRE) {
            plugin.getShopService().returnDeposited(event.getPlayer(), shopHolder);
        }
    }

    private void playClickSound(Player player) {
        player.playSound(player.getLocation(), Sound.UI_BUTTON_CLICK, 0.8f, 1.0f);
    }
}
