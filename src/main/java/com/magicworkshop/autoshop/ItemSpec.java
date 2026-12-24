package com.magicworkshop.autoshop;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class ItemSpec {

    public enum Kind {
        VANILLA,
        CRAFTENGINE,
        SLIMEFUN,
        CUSTOM_FISHING
    }

    private final Kind kind;
    private final String raw;
    private final Material material;
    private final String customId;
    private final String displayName;
    private final List<String> lore;
    private final boolean rejectCustomAsVanilla;

    private ItemSpec(Kind kind, String raw, Material material, String customId, String displayName,
                     List<String> lore, boolean rejectCustomAsVanilla) {
        this.kind = kind;
        this.raw = raw;
        this.material = material;
        this.customId = customId;
        this.displayName = displayName;
        this.lore = lore == null ? new ArrayList<>() : new ArrayList<>(lore);
        this.rejectCustomAsVanilla = rejectCustomAsVanilla;
    }

    public static ItemSpec parse(String raw, String displayName, List<String> lore, boolean rejectCustomAsVanilla) {
        if (raw == null) {
            return null;
        }
        String value = raw.trim();
        if (value.isEmpty()) {
            return null;
        }
        String lower = value.toLowerCase(Locale.ROOT);
        String customId;
        if (lower.startsWith("ce:")) {
            customId = value.substring(3).trim();
            if (customId.isEmpty() || !CustomItemHooks.hasCraftEngine() || !CustomItemHooks.canCreateCraftEngineItem(customId)) {
                return null;
            }
            return new ItemSpec(Kind.CRAFTENGINE, value, null, customId, displayName, lore, rejectCustomAsVanilla);
        }
        if (lower.startsWith("craftengine:")) {
            customId = value.substring("craftengine:".length()).trim();
            if (customId.isEmpty() || !CustomItemHooks.hasCraftEngine() || !CustomItemHooks.canCreateCraftEngineItem(customId)) {
                return null;
            }
            return new ItemSpec(Kind.CRAFTENGINE, value, null, customId, displayName, lore, rejectCustomAsVanilla);
        }
        if (lower.startsWith("cf:")) {
            customId = value.substring(3).trim();
            if (customId.isEmpty() || !CustomItemHooks.hasCustomFishing() || !CustomItemHooks.canCreateCustomFishingItem(customId)) {
                return null;
            }
            return new ItemSpec(Kind.CUSTOM_FISHING, value, null, customId, displayName, lore, rejectCustomAsVanilla);
        }
        if (lower.startsWith("customfishing:")) {
            customId = value.substring("customfishing:".length()).trim();
            if (customId.isEmpty() || !CustomItemHooks.hasCustomFishing() || !CustomItemHooks.canCreateCustomFishingItem(customId)) {
                return null;
            }
            return new ItemSpec(Kind.CUSTOM_FISHING, value, null, customId, displayName, lore, rejectCustomAsVanilla);
        }
        if (lower.startsWith("slimefun:")) {
            customId = value.substring("slimefun:".length()).trim();
            if (customId.isEmpty() || !CustomItemHooks.hasSlimefun() || !CustomItemHooks.canCreateSlimefunItem(customId)) {
                return null;
            }
            return new ItemSpec(Kind.SLIMEFUN, value, null, customId, displayName, lore, rejectCustomAsVanilla);
        }
        if (lower.startsWith("minecraft:")) {
            value = value.substring("minecraft:".length());
        }
        Material material = Material.matchMaterial(value);
        if (material == null || material.isAir()) {
            return null;
        }
        return new ItemSpec(Kind.VANILLA, raw.trim(), material, null, displayName, lore, rejectCustomAsVanilla);
    }

    public Kind getKind() {
        return kind;
    }

    public String getRaw() {
        return raw;
    }

    public boolean isVanilla() {
        return kind == Kind.VANILLA;
    }

    public String getDisplayName() {
        return displayName;
    }

    public List<String> getLore() {
        return lore;
    }

    public boolean matches(ItemStack itemStack) {
        if (itemStack == null || itemStack.getType().isAir()) {
            return false;
        }
        switch (kind) {
            case VANILLA:
                if (itemStack.getType() != material) {
                    return false;
                }
                if (rejectCustomAsVanilla) {
                    if (CustomItemHooks.isCraftEngineCustom(itemStack) || CustomItemHooks.isSlimefunItem(itemStack) || CustomItemHooks.isCustomFishingItem(itemStack)) {
                        return false;
                    }
                }
                return true;
            case CRAFTENGINE:
                return customId.equals(CustomItemHooks.getCraftEngineId(itemStack));
            case SLIMEFUN:
                return CustomItemHooks.matchesSlimefun(itemStack, customId);
            case CUSTOM_FISHING:
                return CustomItemHooks.matchesCustomFishing(itemStack, customId);
            default:
                return false;
        }
    }

    public ItemStack create() {
        return create(null);
    }

    public ItemStack create(Player player) {
        ItemStack itemStack;
        switch (kind) {
            case VANILLA:
                itemStack = new ItemStack(material);
                break;
            case CRAFTENGINE:
                itemStack = CustomItemHooks.createCraftEngineItem(customId);
                break;
            case SLIMEFUN:
                itemStack = CustomItemHooks.createSlimefunItem(customId);
                break;
            case CUSTOM_FISHING:
                itemStack = CustomItemHooks.createCustomFishingItem(customId, player);
                break;
            default:
                itemStack = null;
                break;
        }
        if (itemStack == null) {
            return null;
        }
        itemStack = itemStack.clone();
        ItemMeta meta = itemStack.getItemMeta();
        if (meta != null) {
            if (displayName != null && !displayName.isEmpty()) {
                meta.displayName(Text.parse(displayName));
            }
            if (!lore.isEmpty()) {
                meta.lore(Text.parseList(lore));
            }
            itemStack.setItemMeta(meta);
        }
        return itemStack;
    }

    @Override
    public String toString() {
        return raw;
    }
}
