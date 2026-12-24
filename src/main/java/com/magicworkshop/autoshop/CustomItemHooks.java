package com.magicworkshop.autoshop;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

import java.lang.reflect.Method;
import java.util.Collection;

/**
 * Optional hooks for CraftEngine and Slimefun. Reflection is used so AutoShop
 * can still load when either optional plugin is absent.
 */
public final class CustomItemHooks {

    private static boolean craftEngineAvailable;
    private static Method craftEngineGetId;
    private static Method craftEngineById;
    private static Method craftEngineBuild;

    private static boolean slimefunAvailable;
    private static Method slimefunGetById;
    private static Method slimefunGetItem;
    private static Method slimefunGetByItem;
    private static Method slimefunGetId;

    private static boolean customFishingAvailable;
    private static Method cfGetInstance;
    private static Method cfGetItemManager;
    private static Method cfBuildAny;
    private static Method cfGetCustomFishingItemId;
    private static Method cfGetItemIds;
    private static Method cfCreateContext;

    private CustomItemHooks() {
    }

    public static void init() {
        craftEngineAvailable = false;
        craftEngineGetId = null;
        craftEngineById = null;
        craftEngineBuild = null;

        Plugin craftEngine = Bukkit.getPluginManager().getPlugin("CraftEngine");
        if (craftEngine != null && craftEngine.isEnabled()) {
            try {
                ClassLoader loader = craftEngine.getClass().getClassLoader();
                Class<?> itemsClass = loader.loadClass("net.momirealms.craftengine.bukkit.api.CraftEngineItems");
                Class<?> definitionClass = loader.loadClass("net.momirealms.craftengine.bukkit.item.BukkitItemDefinition");
                Method customId = itemsClass.getMethod("getCustomItemId", ItemStack.class);
                Method byId = itemsClass.getMethod("byId", String.class);
                Method build = definitionClass.getMethod("buildBukkitItem");
                craftEngineGetId = customId;
                craftEngineById = byId;
                craftEngineBuild = build;
                craftEngineAvailable = true;
            } catch (Throwable throwable) {
                AutoShopPlugin.getInstance().getLogger().warning("CraftEngine hook unavailable: " + throwable);
            }
        }

        customFishingAvailable = false;
        cfGetInstance = null;
        cfGetItemManager = null;
        cfBuildAny = null;
        cfGetCustomFishingItemId = null;
        cfGetItemIds = null;
        cfCreateContext = null;

        Plugin customFishing = Bukkit.getPluginManager().getPlugin("CustomFishing");
        if (customFishing != null && customFishing.isEnabled()) {
            try {
                ClassLoader loader = customFishing.getClass().getClassLoader();
                Class<?> pluginClass = loader.loadClass("net.momirealms.customfishing.api.BukkitCustomFishingPlugin");
                Class<?> itemManagerClass = loader.loadClass("net.momirealms.customfishing.api.mechanic.item.ItemManager");
                Class<?> contextClass = loader.loadClass("net.momirealms.customfishing.api.mechanic.context.Context");
                cfGetInstance = pluginClass.getMethod("getInstance");
                cfGetItemManager = pluginClass.getMethod("getItemManager");
                cfBuildAny = itemManagerClass.getMethod("buildAny", contextClass, String.class);
                cfGetCustomFishingItemId = itemManagerClass.getMethod("getCustomFishingItemID", ItemStack.class);
                cfGetItemIds = itemManagerClass.getMethod("getItemIDs");
                cfCreateContext = contextClass.getMethod("player", Player.class);
                customFishingAvailable = true;
            } catch (Throwable throwable) {
                AutoShopPlugin.getInstance().getLogger().warning("CustomFishing hook unavailable: " + throwable);
            }
        }

        slimefunAvailable = false;
        slimefunGetById = null;
        slimefunGetItem = null;
        slimefunGetByItem = null;
        slimefunGetId = null;

        Plugin slimefun = Bukkit.getPluginManager().getPlugin("Slimefun");
        if (slimefun != null && slimefun.isEnabled()) {
            try {
                ClassLoader loader = slimefun.getClass().getClassLoader();
                Class<?> itemClass = loader.loadClass("io.github.thebusybiscuit.slimefun4.api.items.SlimefunItem");
                slimefunGetById = itemClass.getMethod("getById", String.class);
                slimefunGetItem = itemClass.getMethod("getItem");
                slimefunGetByItem = itemClass.getMethod("getByItem", ItemStack.class);
                slimefunGetId = itemClass.getMethod("getId");
                slimefunAvailable = true;
            } catch (Throwable throwable) {
                AutoShopPlugin.getInstance().getLogger().warning("Slimefun hook unavailable: " + throwable);
            }
        }
    }

    public static boolean hasCraftEngine() {
        return craftEngineAvailable;
    }

    public static boolean hasSlimefun() {
        return slimefunAvailable;
    }

    public static String getCraftEngineId(ItemStack itemStack) {
        if (!craftEngineAvailable || craftEngineGetId == null || itemStack == null) {
            return null;
        }
        try {
            Object result = craftEngineGetId.invoke(null, itemStack);
            return result == null ? null : result.toString();
        } catch (Throwable ignored) {
            return null;
        }
    }

    public static boolean isCraftEngineCustom(ItemStack itemStack) {
        return getCraftEngineId(itemStack) != null;
    }

    public static boolean canCreateCraftEngineItem(String id) {
        if (!craftEngineAvailable || craftEngineById == null) {
            return false;
        }
        try {
            Object definition = craftEngineById.invoke(null, id);
            return definition != null;
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static ItemStack createCraftEngineItem(String id) {
        if (!craftEngineAvailable || craftEngineById == null || craftEngineBuild == null) {
            return null;
        }
        try {
            Object definition = craftEngineById.invoke(null, id);
            if (definition == null) {
                return null;
            }
            Object result = craftEngineBuild.invoke(definition);
            return result instanceof ItemStack ? ((ItemStack) result).clone() : null;
        } catch (Throwable ignored) {
            return null;
        }
    }

    public static String getSlimefunId(ItemStack itemStack) {
        if (!slimefunAvailable || slimefunGetByItem == null || slimefunGetId == null || itemStack == null) {
            return null;
        }
        try {
            Object item = slimefunGetByItem.invoke(null, itemStack);
            if (item == null) {
                return null;
            }
            Object id = slimefunGetId.invoke(item);
            return id == null ? null : id.toString();
        } catch (Throwable ignored) {
            return null;
        }
    }

    public static boolean isSlimefunItem(ItemStack itemStack) {
        return getSlimefunId(itemStack) != null;
    }

    public static boolean canCreateSlimefunItem(String id) {
        if (!slimefunAvailable || slimefunGetById == null) {
            return false;
        }
        try {
            return slimefunGetById.invoke(null, id) != null;
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static boolean matchesSlimefun(ItemStack itemStack, String id) {
        if (!slimefunAvailable || slimefunGetByItem == null || slimefunGetById == null) {
            return false;
        }
        try {
            Object found = slimefunGetByItem.invoke(null, itemStack);
            if (found == null) {
                return false;
            }
            Object expected = slimefunGetById.invoke(null, id);
            if (expected == null) {
                return false;
            }
            if (slimefunGetId != null) {
                Object foundId = slimefunGetId.invoke(found);
                Object expectedId = slimefunGetId.invoke(expected);
                if (foundId != null && expectedId != null) {
                    return foundId.toString().equals(expectedId.toString());
                }
            }
            return found == expected;
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static ItemStack createSlimefunItem(String id) {
        if (!slimefunAvailable || slimefunGetById == null || slimefunGetItem == null) {
            return null;
        }
        try {
            Object item = slimefunGetById.invoke(null, id);
            if (item == null) {
                return null;
            }
            Object result = slimefunGetItem.invoke(item);
            return result instanceof ItemStack ? ((ItemStack) result).clone() : null;
        } catch (Throwable ignored) {
            return null;
        }
    }

    public static boolean hasCustomFishing() {
        return customFishingAvailable;
    }

    public static boolean canCreateCustomFishingItem(String id) {
        if (!customFishingAvailable || cfGetInstance == null || cfGetItemManager == null || cfGetItemIds == null) {
            return false;
        }
        try {
            Object plugin = cfGetInstance.invoke(null);
            Object manager = cfGetItemManager.invoke(plugin);
            Object ids = cfGetItemIds.invoke(manager);
            return ids instanceof Collection && ((Collection<?>) ids).contains(id);
        } catch (Throwable ignored) {
            return false;
        }
    }

    public static ItemStack createCustomFishingItem(String id, Player player) {
        if (!customFishingAvailable || cfGetInstance == null || cfGetItemManager == null
                || cfCreateContext == null || cfBuildAny == null) {
            return null;
        }
        try {
            Object plugin = cfGetInstance.invoke(null);
            Object manager = cfGetItemManager.invoke(plugin);
            Object context = cfCreateContext.invoke(null, new Object[]{player});
            Object result = cfBuildAny.invoke(manager, context, "CustomFishing:" + id);
            return result instanceof ItemStack ? ((ItemStack) result).clone() : null;
        } catch (Throwable throwable) {
            AutoShopPlugin.getInstance().getLogger().warning("CustomFishing build failed for '" + id + "': " + throwable);
            return null;
        }
    }

    public static String getCustomFishingId(ItemStack itemStack) {
        if (!customFishingAvailable || cfGetInstance == null || cfGetItemManager == null
                || cfGetCustomFishingItemId == null || itemStack == null) {
            return null;
        }
        try {
            Object plugin = cfGetInstance.invoke(null);
            Object manager = cfGetItemManager.invoke(plugin);
            Object result = cfGetCustomFishingItemId.invoke(manager, itemStack);
            return result == null ? null : result.toString();
        } catch (Throwable ignored) {
            return null;
        }
    }

    public static boolean isCustomFishingItem(ItemStack itemStack) {
        return getCustomFishingId(itemStack) != null;
    }

    public static boolean matchesCustomFishing(ItemStack itemStack, String id) {
        return id != null && id.equals(getCustomFishingId(itemStack));
    }

}
