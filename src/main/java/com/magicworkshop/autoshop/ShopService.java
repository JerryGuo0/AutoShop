package com.magicworkshop.autoshop;

import com.magicworkshop.autoshop.gui.ShopHolder;
import com.magicworkshop.autoshop.gui.ShopLayout;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class ShopService {

    private final Messages messages;
    private final EconomyHook economy;
    private final LimitManager limits;
    private final VipManager vip;

    public ShopService(AutoShopPlugin plugin) {
        this.messages = plugin.getMessages();
        this.economy = plugin.getEconomyHook();
        this.limits = plugin.getLimitManager();
        this.vip = plugin.getVipManager();
    }

    /**
     * Builds a side-effect-free preview of what would be sold right now.
     * This is used for the live GUI lore and again, immediately before a sale.
     */
    public Preview preview(Player player, Shop shop, Inventory inventory) {
        List<SalePlan> plans = new ArrayList<>();
        Map<String, Integer> soldCounts = new LinkedHashMap<>();
        Map<Integer, Integer> fullSalesBySlot = new LinkedHashMap<>();
        int soldTotal = 0;
        double sellableMoney = 0;
        double allMoney = 0;
        int pricedCount = 0;
        int ignoredCount = 0;

        int spentItems = limits.getItemsSold(player.getUniqueId(), shop.getId());
        double spentMoney = limits.getMoneySpent(player.getUniqueId(), shop.getId());
        int dailyItems = vip.dailyItemsLimit(player, shop);
        double dailyMoney = vip.dailyMoneyLimit(player, shop);

        // First sell as many fully-paid items as the total money cap allows.
        for (int slot : ShopLayout.ACQUIRE_INPUT_SLOTS) {
            ItemStack stack = inventory.getItem(slot);
            if (stack == null || stack.getType().isAir()) {
                continue;
            }
            AcquireEntry entry = shop.findAcquireEntry(stack);
            if (entry == null || entry.getPrice() <= 0) {
                ignoredCount += stack.getAmount();
                continue;
            }

            int amount = stack.getAmount();
            double price = vip.acquirePrice(player, entry);
            pricedCount += amount;
            allMoney += amount * price;

            int sell = amount;
            if (dailyItems > 0) {
                sell = Math.min(sell, Math.max(0, dailyItems - spentItems - soldTotal));
            }
            if (dailyMoney > 0) {
                double remainingMoney = dailyMoney - spentMoney - sellableMoney;
                if (remainingMoney <= 0) {
                    sell = 0;
                } else {
                    double allowed = Math.floor((remainingMoney + 1e-9) / price);
                    sell = Math.min(sell, allowed >= Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) allowed);
                }
            }

            if (sell <= 0) {
                continue;
            }

            plans.add(new SalePlan(slot, sell));
            fullSalesBySlot.put(slot, sell);
            soldCounts.merge(entry.getKey(), sell, Integer::sum);
            soldTotal += sell;
            sellableMoney += sell * price;
        }

        // If there is still money left but no remaining item fits completely,
        // sell one more item and pay only the residual amount. The excess value
        // is intentionally not paid.
        if (dailyMoney > 0) {
            double remainingMoney = dailyMoney - spentMoney - sellableMoney;
            boolean itemRoom = dailyItems <= 0 || soldTotal < dailyItems - spentItems;
            if (remainingMoney > 0 && itemRoom) {
                for (int slot : ShopLayout.ACQUIRE_INPUT_SLOTS) {
                    ItemStack stack = inventory.getItem(slot);
                    if (stack == null || stack.getType().isAir()) {
                        continue;
                    }
                    AcquireEntry entry = shop.findAcquireEntry(stack);
                    if (entry == null || entry.getPrice() <= 0) {
                        continue;
                    }
                    int unsold = stack.getAmount() - fullSalesBySlot.getOrDefault(slot, 0);
                    if (unsold <= 0) {
                        continue;
                    }
                    plans.add(new SalePlan(slot, 1));
                    soldCounts.merge(entry.getKey(), 1, Integer::sum);
                    soldTotal++;
                    sellableMoney += remainingMoney;
                    break;
                }
            }
        }

        int overLimitCount = Math.max(0, pricedCount - soldTotal);
        return new Preview(plans, soldCounts, soldTotal, sellableMoney, allMoney,
                pricedCount, ignoredCount, overLimitCount, spentItems, spentMoney);
    }

    public void sell(Player player, Shop shop, ShopHolder holder) {
        if (holder == null || holder.isProcessed() || holder.isSelling()) {
            return;
        }
        Inventory inventory = holder.getInventory();
        if (inventory == null) {
            return;
        }
        if (!economy.isReady()) {
            messages.send(player, "economy-unavailable", Map.of());
            return;
        }

        holder.setSelling(true);
        try {
            Preview preview = preview(player, shop, inventory);
            if (preview.plans.isEmpty() || preview.sellableMoney <= 0) {
                if (preview.pricedCount == 0) {
                    messages.send(player, "acquire-nothing", Map.of());
                } else {
                    messages.send(player, "acquire-limit-reached", Map.of());
                }
                return;
            }

            if (!economy.deposit(player, preview.sellableMoney)) {
                messages.send(player, "acquire-failed", Map.of());
                return;
            }

            for (SalePlan plan : preview.plans) {
                ItemStack stack = inventory.getItem(plan.slot);
                if (stack == null || stack.getType().isAir()) {
                    continue;
                }
                int remainder = stack.getAmount() - plan.amount;
                if (remainder <= 0) {
                    inventory.setItem(plan.slot, null);
                } else {
                    stack.setAmount(remainder);
                    inventory.setItem(plan.slot, stack);
                }
            }

            limits.record(player.getUniqueId(), shop.getId(),
                    preview.soldCounts, preview.soldTotal, preview.sellableMoney);

            messages.send(player, "acquire-sold", Map.of(
                    "amount", String.valueOf(preview.soldTotal),
                    "money", economy.format(preview.sellableMoney)
            ));
            int left = preview.ignoredCount + preview.overLimitCount;
            if (left > 0) {
                messages.send(player, "acquire-left", Map.of("amount", String.valueOf(left)));
            }
        } finally {
            holder.setSelling(false);
        }
    }

    /**
     * Closing an acquisition GUI always returns every item that is still in the
     * input slots and never performs a sale.
     */
    public void returnDeposited(Player player, ShopHolder holder) {
        if (holder == null || holder.isProcessed()) {
            return;
        }
        holder.setProcessed(true);
        Inventory inventory = holder.getInventory();
        if (inventory == null) {
            return;
        }
        ReturnResult result = returnItems(player, inventory);
        if (result.dropped > 0) {
            messages.send(player, "acquire-dropped", Map.of());
        }
    }

    public void buy(Player player, Shop shop, SaleEntry entry) {
        buy(player, shop, entry, BuyMode.ONE);
    }

    public void buy(Player player, Shop shop, SaleEntry entry, BuyMode mode) {
        if (shop == null || entry == null) {
            return;
        }
        if (!shop.canUse(player)) {
            messages.send(player, "no-permission", Map.of());
            return;
        }
        if (entry.getPermission() != null && !player.hasPermission(entry.getPermission())) {
            messages.send(player, "sale-item-no-permission", Map.of());
            return;
        }
        if (!economy.isReady()) {
            messages.send(player, "economy-unavailable", Map.of());
            return;
        }

        ItemStack prototype = entry.getItem().create(player);
        if (prototype == null) {
            messages.send(player, "sale-failed", Map.of());
            return;
        }
        int maxStack = Math.max(1, prototype.getMaxStackSize());
        int capacity = capacityFor(player, prototype);
        BuyMode actualMode = mode == null ? BuyMode.ONE : mode;

        int quantity = switch (actualMode) {
            case ONE -> 1;
            case STACK -> maxStack;
            case FILL -> capacity;
        };
        if (capacity <= 0 || (actualMode != BuyMode.FILL && quantity > capacity)) {
            messages.send(player, "sale-no-space", Map.of());
            return;
        }

        double unitPrice = entry.getPrice();
        int affordable = Integer.MAX_VALUE;
        if (unitPrice > 0) {
            double balance = economy.balance(player);
            if (balance + 1e-9 < unitPrice) {
                messages.send(player, "sale-no-money", Map.of("money", economy.format(unitPrice)));
                return;
            }
            double allowed = Math.floor((balance + 1e-9) / unitPrice);
            affordable = allowed >= Integer.MAX_VALUE ? Integer.MAX_VALUE : (int) allowed;
        }

        if (actualMode == BuyMode.FILL) {
            quantity = Math.min(quantity, affordable);
            if (quantity <= 0) {
                messages.send(player, "sale-no-money", Map.of("money", economy.format(unitPrice)));
                return;
            }
        } else if (quantity > affordable) {
            messages.send(player, "sale-no-money", Map.of("money", economy.format(unitPrice * quantity)));
            return;
        }

        double totalCost = unitPrice * quantity;
        if (totalCost > 0 && !economy.withdraw(player, totalCost)) {
            if (economy.balance(player) < totalCost) {
                messages.send(player, "sale-no-money", Map.of("money", economy.format(totalCost)));
            } else {
                messages.send(player, "economy-error", Map.of());
            }
            return;
        }

        int remaining = quantity;
        List<ItemStack> purchased = new ArrayList<>();
        while (remaining > 0) {
            int stackSize = Math.min(maxStack, remaining);
            ItemStack stack = prototype.clone();
            stack.setAmount(stackSize);
            purchased.add(stack);
            remaining -= stackSize;
        }
        Map<Integer, ItemStack> leftovers = player.getInventory().addItem(purchased.toArray(new ItemStack[0]));
        if (!leftovers.isEmpty()) {
            for (ItemStack leftover : leftovers.values()) {
                if (leftover != null && !leftover.getType().isAir() && player.getWorld() != null) {
                    player.getWorld().dropItemNaturally(player.getLocation(), leftover);
                }
            }
        }

        messages.sendWithComponent(player, "sale-success", Map.of(
                "amount", String.valueOf(quantity),
                "money", economy.format(totalCost)
        ), "item", displayName(entry, prototype));
    }

    private Component displayName(SaleEntry entry, ItemStack itemStack) {
        Component name = null;
        ItemMeta meta = itemStack.getItemMeta();
        if (meta != null) {
            name = meta.displayName();
        }
        if (name == null) {
            if (entry.getItem().isVanilla()) {
                name = Component.translatable(itemStack.translationKey());
            } else {
                name = itemStack.effectiveName();
            }
        }
        if (name == null) {
            name = Component.text(entry.getItem().getRaw());
        }
        return name.decoration(TextDecoration.ITALIC, false);
    }

    private int capacityFor(Player player, ItemStack prototype) {
        int maxStack = Math.max(1, prototype.getMaxStackSize());
        int capacity = 0;
        for (ItemStack content : player.getInventory().getStorageContents()) {
            if (content == null || content.getType().isAir()) {
                capacity += maxStack;
            } else if (content.isSimilar(prototype)) {
                capacity += Math.max(0, maxStack - content.getAmount());
            }
        }
        return capacity;
    }

    private ReturnResult returnItems(Player player, Inventory inventory) {
        List<ItemStack> items = new ArrayList<>();
        int returned = 0;
        for (int slot : ShopLayout.ACQUIRE_INPUT_SLOTS) {
            ItemStack stack = inventory.getItem(slot);
            if (stack == null || stack.getType().isAir()) {
                continue;
            }
            ItemStack copy = stack.clone();
            returned += copy.getAmount();
            items.add(copy);
            inventory.setItem(slot, null);
        }
        if (items.isEmpty()) {
            return new ReturnResult(0, 0);
        }

        int dropped = 0;
        Map<Integer, ItemStack> leftovers = player.getInventory().addItem(items.toArray(new ItemStack[0]));
        for (ItemStack leftover : leftovers.values()) {
            if (leftover == null || leftover.getType().isAir()) {
                continue;
            }
            dropped += leftover.getAmount();
            if (player.getWorld() != null) {
                player.getWorld().dropItemNaturally(player.getLocation(), leftover);
            }
        }
        return new ReturnResult(returned, dropped);
    }

    public enum BuyMode {
        ONE,
        STACK,
        FILL
    }

    public static final class Preview {
        private final List<SalePlan> plans;
        private final Map<String, Integer> soldCounts;
        private final int soldTotal;
        private final double sellableMoney;
        private final double allMoney;
        private final int pricedCount;
        private final int ignoredCount;
        private final int overLimitCount;
        private final int spentItems;
        private final double spentMoney;

        private Preview(List<SalePlan> plans, Map<String, Integer> soldCounts, int soldTotal,
                        double sellableMoney, double allMoney, int pricedCount, int ignoredCount,
                        int overLimitCount, int spentItems, double spentMoney) {
            this.plans = plans;
            this.soldCounts = soldCounts;
            this.soldTotal = soldTotal;
            this.sellableMoney = sellableMoney;
            this.allMoney = allMoney;
            this.pricedCount = pricedCount;
            this.ignoredCount = ignoredCount;
            this.overLimitCount = overLimitCount;
            this.spentItems = spentItems;
            this.spentMoney = spentMoney;
        }

        public double getAllMoney() {
            return allMoney;
        }

        public double getSellableMoney() {
            return sellableMoney;
        }

        public int getPricedCount() {
            return pricedCount;
        }

        public int getIgnoredCount() {
            return ignoredCount;
        }

        public int getOverLimitCount() {
            return overLimitCount;
        }

        public int getSpentItems() {
            return spentItems;
        }

        public double getSpentMoney() {
            return spentMoney;
        }

        public int getSoldTotal() {
            return soldTotal;
        }
    }

    private static final class ReturnResult {
        private final int returned;
        private final int dropped;

        private ReturnResult(int returned, int dropped) {
            this.returned = returned;
            this.dropped = dropped;
        }
    }

    private static final class SalePlan {
        private final int slot;
        private final int amount;

        private SalePlan(int slot, int amount) {
            this.slot = slot;
            this.amount = amount;
        }
    }
}
