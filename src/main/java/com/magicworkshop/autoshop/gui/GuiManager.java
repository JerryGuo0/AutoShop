package com.magicworkshop.autoshop.gui;

import com.magicworkshop.autoshop.AcquireEntry;
import com.magicworkshop.autoshop.AutoShopPlugin;
import com.magicworkshop.autoshop.Messages;
import com.magicworkshop.autoshop.SaleEntry;
import com.magicworkshop.autoshop.Shop;
import com.magicworkshop.autoshop.ShopButton;
import com.magicworkshop.autoshop.ShopService;
import com.magicworkshop.autoshop.ShopType;
import com.magicworkshop.autoshop.Text;
import com.magicworkshop.autoshop.VipManager;
import com.destroystokyo.paper.profile.PlayerProfile;
import com.destroystokyo.paper.profile.ProfileProperty;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class GuiManager {

    private static final String SEPARATOR = "&f------------------------";
    private static final String BACK_TEXTURE =
            "eyJ0ZXh0dXJlcyI6eyJTS0lOIjp7InVybCI6Imh0dHA6Ly90ZXh0dXJlcy5taW5lY3JhZnQubmV0L3RleHR1cmUvNjllYTFkODYyNDdmNGFmMzUxZWQxODY2YmNhNmEzMDQwYTA2YzY4MTc3Yzc4ZTQyMzE2YTEwOThlNjBmYjdkMyJ9fX0=";

    private final AutoShopPlugin plugin;
    private final Messages messages;
    private final VipManager vip;

    public GuiManager(AutoShopPlugin plugin) {
        this.plugin = plugin;
        this.messages = plugin.getMessages();
        this.vip = plugin.getVipManager();
    }

    public void openShopList(Player player, int requestedPage) {
        List<Shop> shops = plugin.getShopManager().getVisibleShops(player);
        if (shops.isEmpty()) {
            messages.send(player, "no-shops", Map.of());
            return;
        }
        int totalPages = Math.max(1, (shops.size() + ShopLayout.CONTENT_SLOTS.length - 1) / ShopLayout.CONTENT_SLOTS.length);
        int page = Math.max(0, Math.min(requestedPage, totalPages - 1));
        ShopHolder holder = new ShopHolder(ShopHolder.Kind.SHOP_LIST, null, page);
        Inventory inventory = Bukkit.createInventory(holder, ShopLayout.SIZE, Text.parse(messages.get("shop-list-title")));
        holder.setInventory(inventory);
        fillBorder(inventory);
        fillContentBackground(inventory);

        int start = page * ShopLayout.CONTENT_SLOTS.length;
        int end = Math.min(shops.size(), start + ShopLayout.CONTENT_SLOTS.length);
        for (int i = start; i < end; i++) {
            Shop shop = shops.get(i);
            int slot = ShopLayout.CONTENT_SLOTS[i - start];
            ItemStack icon = iconOf(shop, player);
            setDisplayName(icon, shop.getTitle());
            List<String> lore = new ArrayList<>();
            lore.add(SEPARATOR);
            lore.add("");
            lore.add(shop.getType() == ShopType.ACQUIRE
                    ? messages.get("shop-list-type-acquire")
                    : messages.get("shop-list-type-sale"));
            lore.add(messages.get("shop-list-action"));
            if (shop.getType() == ShopType.ACQUIRE) {
                lore.add(messages.get("shop-list-right-click-acquire"));
            }
            if (shop.getPermission() != null) {
                lore.add(messages.get("shop-list-permission", Map.of("permission", shop.getPermission())));
            }
            lore.add("");
            lore.add(SEPARATOR);
            appendLore(icon, lore);
            inventory.setItem(slot, icon);
            holder.getShopSlots().put(slot, shop);
        }

        if (page > 0) {
            inventory.setItem(ShopLayout.PREVIOUS_SLOT, navigationButton(Material.ARROW,
                    messages.get("previous"), "previous-lore"));
        }
        if (page + 1 < totalPages) {
            inventory.setItem(ShopLayout.NEXT_SLOT, navigationButton(Material.ARROW,
                    messages.get("next"), "next-lore"));
        }
        inventory.setItem(ShopLayout.CLOSE_SLOT, navigationButton(Material.BARRIER,
                messages.get("close"), "close-lore"));
        player.openInventory(inventory);
    }

    public void openShop(Player player, Shop shop) {
        if (shop == null) {
            return;
        }
        if (!shop.canUse(player)) {
            messages.send(player, "no-permission", Map.of());
            return;
        }
        if (shop.getType() == ShopType.COMMAND) {
            String command = shop.getOpenCommand();
            if (command != null && !command.isBlank()) {
                Bukkit.getScheduler().runTask(plugin, () -> {
                    if (player.isOnline()) {
                        player.performCommand(command);
                    }
                });
            }
            return;
        }
        if (shop.getType() == ShopType.ACQUIRE) {
            openAcquisition(player, shop);
        } else {
            openSale(player, shop, 0);
        }
    }

    public void openAcquisition(Player player, Shop shop) {
        ShopHolder holder = new ShopHolder(ShopHolder.Kind.ACQUIRE, shop, 0);
        Inventory inventory = Bukkit.createInventory(holder, ShopLayout.SIZE, Text.parse(shop.getTitle()));
        holder.setInventory(inventory);
        fillBorder(inventory);
        for (int slot : ShopLayout.ACQUIRE_INPUT_SLOTS) {
            inventory.setItem(slot, null);
        }

        inventory.setItem(ShopLayout.ACQUIRE_HELP_SLOT, button(Material.BOOK,
                messages.get("acquire-help-name"), messages.getLines("acquire-help-lore", limitPlaceholders(player, shop))));
        inventory.setItem(ShopLayout.ACQUIRE_RETURN_SLOT, menuBackButton());
        inventory.setItem(ShopLayout.ACQUIRE_CLOSE_SLOT, navigationButton(Material.BARRIER,
                messages.get("close"), "acquire-close-lore"));
        refreshAcquisitionPreview(player, holder);
        player.openInventory(inventory);
    }

    public void openSale(Player player, Shop shop, int requestedPage) {
        List<SaleEntry> entries = shop.getSaleEntries();
        int totalPages = Math.max(1, (entries.size() + ShopLayout.CONTENT_SLOTS.length - 1) / ShopLayout.CONTENT_SLOTS.length);
        int page = Math.max(0, Math.min(requestedPage, totalPages - 1));
        ShopHolder holder = new ShopHolder(ShopHolder.Kind.SALE, shop, page);
        Inventory inventory = Bukkit.createInventory(holder, ShopLayout.SIZE, Text.parse(shop.getTitle()));
        holder.setInventory(inventory);
        fillBorder(inventory);
        fillContentBackground(inventory);

        int start = page * ShopLayout.CONTENT_SLOTS.length;
        int end = Math.min(entries.size(), start + ShopLayout.CONTENT_SLOTS.length);
        for (int i = start; i < end; i++) {
            SaleEntry entry = entries.get(i);
            int slot = ShopLayout.CONTENT_SLOTS[i - start];
            ItemStack icon = entry.getItem().create(player);
            if (icon == null) {
                icon = new ItemStack(Material.BARRIER);
            }
            List<String> lore = new ArrayList<>();
            lore.add(SEPARATOR);
            lore.add("");
            lore.add(messages.get("sale-price-line", Map.of("price", plugin.getEconomyHook().format(entry.getPrice()))));
            lore.add(messages.get("sale-amount-line", Map.of("amount", String.valueOf(Math.max(1, icon.getMaxStackSize())))));
            if (entry.getPermission() != null) {
                lore.add(messages.get("sale-permission-line", Map.of("permission", entry.getPermission())));
            }
            lore.add("");
            lore.add(messages.get("sale-click-line"));
            lore.add(messages.get("sale-right-click-line"));
            lore.add(messages.get("sale-shift-click-line"));
            lore.add(SEPARATOR);
            appendLore(icon, lore);
            inventory.setItem(slot, icon);
            holder.getSaleSlots().put(slot, entry);
        }

        for (ShopButton button : shop.getButtons()) {
            ItemStack icon = button.create(player);
            if (icon != null) {
                inventory.setItem(button.getSlot(), icon);
            }
        }

        inventory.setItem(ShopLayout.BACK_SLOT, menuBackButton());
        if (page > 0) {
            inventory.setItem(ShopLayout.PREVIOUS_SLOT, navigationButton(Material.ARROW,
                    messages.get("previous"), "previous-lore"));
        }
        if (page + 1 < totalPages) {
            inventory.setItem(ShopLayout.NEXT_SLOT, navigationButton(Material.ARROW,
                    messages.get("next"), "next-lore"));
        }
        inventory.setItem(ShopLayout.CLOSE_SLOT, navigationButton(Material.BARRIER,
                messages.get("close"), "close-lore"));
        player.openInventory(inventory);
    }

    public void openPriceList(Player player, Shop shop, int requestedPage) {
        if (shop == null || shop.getType() != ShopType.ACQUIRE) {
            return;
        }
        List<AcquireEntry> entries = shop.getAcquireEntries();
        int totalPages = Math.max(1, (entries.size() + ShopLayout.CONTENT_SLOTS.length - 1) / ShopLayout.CONTENT_SLOTS.length);
        int page = Math.max(0, Math.min(requestedPage, totalPages - 1));
        ShopHolder holder = new ShopHolder(ShopHolder.Kind.PRICE_LIST, shop, page);
        Component title = Text.parse(shop.getTitle()).append(Text.parse(messages.get("price-list-suffix")));
        Inventory inventory = Bukkit.createInventory(holder, ShopLayout.SIZE, title);
        holder.setInventory(inventory);
        fillBorder(inventory);
        fillContentBackground(inventory);

        int start = page * ShopLayout.CONTENT_SLOTS.length;
        int end = Math.min(entries.size(), start + ShopLayout.CONTENT_SLOTS.length);
        for (int i = start; i < end; i++) {
            AcquireEntry entry = entries.get(i);
            int slot = ShopLayout.CONTENT_SLOTS[i - start];
            ItemStack icon = entry.getItem().create(player);
            if (icon == null) {
                icon = new ItemStack(Material.BARRIER);
            }
            List<String> lore = new ArrayList<>();
            lore.add(SEPARATOR);
            lore.add("");
            lore.add(messages.get("price-line", Map.of("price",
                    plugin.getEconomyHook().format(vip.acquirePrice(player, entry)))));
            lore.add(priceLimitLine(shop, entry));
            lore.add("");
            lore.add(SEPARATOR);
            appendLore(icon, lore);
            inventory.setItem(slot, icon);
            holder.getAcquireSlots().put(slot, entry);
        }

        inventory.setItem(ShopLayout.BACK_SLOT, menuBackButton());
        if (page > 0) {
            inventory.setItem(ShopLayout.PREVIOUS_SLOT, navigationButton(Material.ARROW,
                    messages.get("previous"), "previous-lore"));
        }
        if (page + 1 < totalPages) {
            inventory.setItem(ShopLayout.NEXT_SLOT, navigationButton(Material.ARROW,
                    messages.get("next"), "next-lore"));
        }
        inventory.setItem(ShopLayout.CLOSE_SLOT, navigationButton(Material.BARRIER,
                messages.get("close"), "close-lore"));
        player.openInventory(inventory);
    }

    public void refreshAcquisitionPreview(Player player, ShopHolder holder) {
        if (holder == null || holder.getKind() != ShopHolder.Kind.ACQUIRE || holder.isProcessed()) {
            return;
        }
        Shop shop = holder.getShop();
        Inventory inventory = holder.getInventory();
        if (shop == null || inventory == null) {
            return;
        }
        ShopService.Preview preview = plugin.getShopService().preview(player, shop, inventory);

        Map<String, String> placeholders = new HashMap<>();
        placeholders.put("total", plugin.getEconomyHook().format(preview.getAllMoney()));
        placeholders.put("sellable", plugin.getEconomyHook().format(preview.getSellableMoney()));
        placeholders.put("ignored", String.valueOf(preview.getIgnoredCount()));
        placeholders.put("over_limit", String.valueOf(preview.getOverLimitCount()));
        placeholders.put("money_limit", moneyLimit(player, shop));
        placeholders.put("money_left", moneyLeft(player, shop, preview.getSpentMoney()));
        placeholders.put("item_limit", itemLimit(player, shop));
        placeholders.put("item_left", itemLeft(player, shop, preview.getSpentItems()));
        placeholders.put("default_limit", defaultItemLimit(shop));

        ItemStack sellButton = button(Material.EMERALD_BLOCK,
                messages.get("acquire-sell-name"),
                messages.getLines("acquire-sell-lore", placeholders));
        inventory.setItem(ShopLayout.ACQUIRE_SELL_SLOT, sellButton);
    }

    private String moneyLimit(Player player, Shop shop) {
        double limit = vip.dailyMoneyLimit(player, shop);
        return limit > 0 ? plugin.getEconomyHook().format(limit) : "无";
    }

    private String moneyLeft(Player player, Shop shop, double spent) {
        double limit = vip.dailyMoneyLimit(player, shop);
        if (limit <= 0) {
            return "无";
        }
        return plugin.getEconomyHook().format(Math.max(0, limit - spent));
    }

    private String itemLimit(Player player, Shop shop) {
        int limit = vip.dailyItemsLimit(player, shop);
        return limit > 0 ? String.valueOf(limit) : "无";
    }

    private String itemLeft(Player player, Shop shop, int spent) {
        int limit = vip.dailyItemsLimit(player, shop);
        if (limit <= 0) {
            return "无";
        }
        return String.valueOf(Math.max(0, limit - spent));
    }

    private String defaultItemLimit(Shop shop) {
        return shop.getDefaultItemDaily() > 0 ? String.valueOf(shop.getDefaultItemDaily()) : "无";
    }

    private String priceLimitLine(Shop shop, AcquireEntry entry) {
        int limit = entry.getDailyLimit() >= 0 ? entry.getDailyLimit() : shop.getDefaultItemDaily();
        if (limit <= 0) {
            return messages.get("price-unlimited");
        }
        return messages.get("price-limit-line", Map.of("limit", String.valueOf(limit)));
    }

    private Map<String, String> limitPlaceholders(Player player, Shop shop) {
        return Map.of(
                "shop", shop.getTitle(),
                "money_limit", moneyLimit(player, shop),
                "item_limit", itemLimit(player, shop),
                "default_limit", defaultItemLimit(shop)
        );
    }

    private ItemStack iconOf(Shop shop, Player player) {
        ItemStack icon = shop.getIcon() == null ? null : shop.getIcon().create(player);
        return icon == null ? new ItemStack(Material.BARRIER) : icon;
    }

    private void fillBorder(Inventory inventory) {
        ItemStack filler = filler(Material.BLUE_STAINED_GLASS_PANE);
        for (int slot = 0; slot < ShopLayout.SIZE; slot++) {
            if (ShopLayout.isBorderSlot(slot)) {
                inventory.setItem(slot, filler.clone());
            }
        }
    }

    private void fillContentBackground(Inventory inventory) {
        ItemStack filler = filler(Material.LIGHT_GRAY_STAINED_GLASS_PANE);
        for (int slot : ShopLayout.CONTENT_SLOTS) {
            inventory.setItem(slot, filler.clone());
        }
    }

    private ItemStack filler(Material material) {
        ItemStack itemStack = new ItemStack(material);
        ItemMeta meta = itemStack.getItemMeta();
        if (meta != null) {
            meta.displayName(Text.parse(" "));
            itemStack.setItemMeta(meta);
        }
        return itemStack;
    }

    private ItemStack navigationButton(Material material, String name, String loreKey) {
        return button(material, name, messages.getLines(loreKey, Map.of()));
    }

    private ItemStack menuBackButton() {
        ItemStack itemStack = new ItemStack(Material.PLAYER_HEAD);
        if (itemStack.getItemMeta() instanceof SkullMeta meta) {
            PlayerProfile profile = Bukkit.getServer().createProfile(UUID.randomUUID(), "AutoShop");
            profile.setProperty(new ProfileProperty("textures", BACK_TEXTURE));
            meta.setPlayerProfile(profile);
            meta.displayName(Text.parse(messages.get("back")));
            meta.lore(Text.parseList(messages.getLines("back-lore", Map.of())));
            itemStack.setItemMeta(meta);
        }
        return itemStack;
    }

    private void setDisplayName(ItemStack itemStack, String name) {
        if (itemStack == null || itemStack.getType().isAir()) {
            return;
        }
        ItemMeta meta = itemStack.getItemMeta();
        if (meta != null) {
            meta.displayName(Text.parse(name));
            itemStack.setItemMeta(meta);
        }
    }

    private ItemStack button(Material material, String name, List<String> lore) {
        ItemStack itemStack = new ItemStack(material);
        ItemMeta meta = itemStack.getItemMeta();
        if (meta != null) {
            meta.displayName(Text.parse(name));
            if (lore != null && !lore.isEmpty()) {
                meta.lore(Text.parseList(lore));
            }
            itemStack.setItemMeta(meta);
        }
        return itemStack;
    }

    private void appendLore(ItemStack itemStack, List<String> extraLore) {
        if (itemStack == null || itemStack.getType().isAir()) {
            return;
        }
        ItemMeta meta = itemStack.getItemMeta();
        if (meta == null) {
            return;
        }
        List<Component> lore = meta.lore() == null
                ? new ArrayList<>()
                : new ArrayList<>(meta.lore());
        lore.addAll(Text.parseList(extraLore));
        meta.lore(lore);
        itemStack.setItemMeta(meta);
    }
}
