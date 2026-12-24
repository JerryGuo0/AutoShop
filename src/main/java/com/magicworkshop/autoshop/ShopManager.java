package com.magicworkshop.autoshop;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

public final class ShopManager {

    private final AutoShopPlugin plugin;
    private final File shopsFolder;
    private final Map<String, Shop> shopsById = new LinkedHashMap<>();
    private final List<Shop> shops = new ArrayList<>();
    private final Set<String> hiddenShopIds = new HashSet<>();
    private boolean rejectCustomAsVanilla = true;

    public ShopManager(AutoShopPlugin plugin) {
        this.plugin = plugin;
        this.shopsFolder = new File(plugin.getDataFolder(), "shops");
    }

    public void reload() {
        rejectCustomAsVanilla = plugin.getConfig().getBoolean("settings.reject-custom-as-vanilla", true);
        hiddenShopIds.clear();

        Map<String, Shop> loaded = new LinkedHashMap<>();
        ConfigurationSection shopsSection = plugin.getConfig().getConfigurationSection("shops");
        if (shopsSection == null) {
            plugin.getLogger().warning("config.yml has no 'shops' section.");
        } else {
            for (String shopId : shopsSection.getKeys(false)) {
                ConfigurationSection shopSection = shopsSection.getConfigurationSection(shopId);
                if (shopSection == null) {
                    continue;
                }
                if (!shopSection.getBoolean("show-in-list", true)) {
                    hiddenShopIds.add(shopId);
                }
                Shop shop = parseShop(shopId, shopSection);
                if (shop != null) {
                    loaded.put(shopId, shop);
                }
            }
        }
        shopsById.clear();
        shopsById.putAll(loaded);
        shops.clear();
        shops.addAll(loaded.values());
        plugin.getLogger().info("Loaded " + shops.size() + " shops.");
    }

    private Shop parseShop(String shopId, ConfigurationSection section) {
        ShopType type = ShopType.parse(section.getString("type", "ACQUIRE"));
        if (type == null) {
            plugin.getLogger().warning("Shop '" + shopId + "' has an invalid type: " + section.getString("type"));
            return null;
        }
        String title = section.getString("title", "&6" + shopId);
        String permission = emptyToNull(section.getString("permission"));
        double dailyMoney = section.getDouble("limits.daily-money", 0D);
        int dailyItems = Math.max(0, section.getInt("limits.daily-items", 0));
        int defaultItemDaily = Math.max(0, section.getInt("limits.daily-item-default", 0));

        if (type == ShopType.COMMAND) {
            String openCommand = emptyToNull(section.getString("command"));
            if (openCommand == null) {
                plugin.getLogger().warning("Shop '" + shopId + "' has no 'command' value.");
                return null;
            }
            ItemSpec icon = null;
            String iconRaw = section.getString("icon");
            if (iconRaw != null && !iconRaw.isBlank()) {
                icon = ItemSpec.parse(iconRaw, null, null, rejectCustomAsVanilla);
                if (icon == null) {
                    plugin.getLogger().warning("Shop '" + shopId + "' icon could not resolve: " + iconRaw);
                }
            }
            if (icon == null) {
                icon = ItemSpec.parse("minecraft:barrier", null, null, rejectCustomAsVanilla);
            }
            return new Shop(shopId, type, title, icon, permission, dailyMoney, dailyItems, defaultItemDaily,
                    new ArrayList<>(), new ArrayList<>(), new ArrayList<>(), null, openCommand);
        }

        String folderName = section.getString("folder", shopId);
        if (folderName == null || !folderName.matches("[A-Za-z0-9_-]+")) {
            plugin.getLogger().warning("Shop '" + shopId + "' has an invalid folder name: " + folderName);
            return null;
        }
        File folder = new File(shopsFolder, folderName);
        if (!folder.isDirectory()) {
            plugin.getLogger().warning("Shop '" + shopId + "' folder is missing: " + folder.getPath());
            return null;
        }

        List<CategoryFile> categories = loadCategories(shopId, folder);
        if (categories.isEmpty()) {
            plugin.getLogger().warning("Shop '" + shopId + "' has no category files in " + folder.getPath());
            return null;
        }

        List<AcquireEntry> acquireEntries = new ArrayList<>();
        List<SaleEntry> saleEntries = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (CategoryFile category : categories) {
            ConfigurationSection itemsSection = category.yaml.getConfigurationSection("items");
            if (itemsSection == null) {
                plugin.getLogger().warning("Shop '" + shopId + "' category file has no 'items' section: " + category.file.getName());
                continue;
            }
            for (String itemKey : itemsSection.getKeys(false)) {
                if (!seen.add(itemKey)) {
                    plugin.getLogger().warning("Shop '" + shopId + "' has duplicate item key '" + itemKey + "' in " + category.file.getName() + "; skipped.");
                    continue;
                }
                ConfigurationSection itemSection = itemsSection.getConfigurationSection(itemKey);
                if (itemSection == null) {
                    continue;
                }
                String rawItem = itemSection.getString("item");
                if (rawItem == null) {
                    plugin.getLogger().warning("Shop '" + shopId + "' item '" + itemKey + "' has no 'item' value.");
                    continue;
                }
                String displayName = emptyToNull(itemSection.getString("display-name"));
                List<String> lore = itemSection.getStringList("lore");
                ItemSpec itemSpec = ItemSpec.parse(rawItem, displayName, lore, rejectCustomAsVanilla);
                if (itemSpec == null) {
                    plugin.getLogger().warning("Shop '" + shopId + "' item '" + itemKey + "' could not resolve: " + rawItem);
                    continue;
                }
                double price = itemSection.getDouble("price", Double.NaN);
                if (Double.isNaN(price) || price < 0) {
                    if (type == ShopType.ACQUIRE) {
                        plugin.getLogger().warning("Shop '" + shopId + "' acquisition item '" + itemKey + "' has no valid price; it will not be bought.");
                    } else {
                        plugin.getLogger().warning("Shop '" + shopId + "' sale item '" + itemKey + "' has no valid price; skipped.");
                    }
                    continue;
                }
                if (type == ShopType.ACQUIRE) {
                    int dailyLimit = itemSection.contains("daily-limit") ? itemSection.getInt("daily-limit") : -1;
                    if (dailyLimit < -1) {
                        dailyLimit = -1;
                    }
                    acquireEntries.add(new AcquireEntry(itemKey, itemSpec, price, dailyLimit));
                } else {
                    int amount = itemSection.getInt("amount", 1);
                    amount = Math.max(1, Math.min(64, amount));
                    String itemPermission = emptyToNull(itemSection.getString("permission"));
                    saleEntries.add(new SaleEntry(itemKey, itemSpec, price, amount, itemPermission));
                }
            }
        }

        if (acquireEntries.isEmpty() && saleEntries.isEmpty()) {
            plugin.getLogger().warning("Shop '" + shopId + "' has no valid items; skipped.");
            return null;
        }

        List<ShopButton> buttons = new ArrayList<>();
        ConfigurationSection buttonsSection = section.getConfigurationSection("buttons");
        if (buttonsSection != null) {
            for (String buttonKey : buttonsSection.getKeys(false)) {
                ConfigurationSection buttonSection = buttonsSection.getConfigurationSection(buttonKey);
                if (buttonSection == null) {
                    continue;
                }
                int slot = buttonSection.getInt("slot", -1);
                if (slot < 0 || slot >= 54) {
                    plugin.getLogger().warning("Shop '" + shopId + "' button '" + buttonKey + "' has an invalid slot.");
                    continue;
                }
                String buttonIconRaw = buttonSection.getString("icon");
                if (buttonIconRaw == null) {
                    plugin.getLogger().warning("Shop '" + shopId + "' button '" + buttonKey + "' has no icon.");
                    continue;
                }
                String buttonName = emptyToNull(buttonSection.getString("display-name"));
                List<String> buttonLore = buttonSection.getStringList("lore");
                ItemSpec buttonIcon = ItemSpec.parse(buttonIconRaw, buttonName, buttonLore, rejectCustomAsVanilla);
                if (buttonIcon == null) {
                    plugin.getLogger().warning("Shop '" + shopId + "' button '" + buttonKey + "' icon could not resolve: " + buttonIconRaw);
                    continue;
                }
                String buttonCommand = emptyToNull(buttonSection.getString("command"));
                if (buttonCommand == null) {
                    plugin.getLogger().warning("Shop '" + shopId + "' button '" + buttonKey + "' has no command.");
                    continue;
                }
                buttons.add(new ShopButton(slot, buttonIcon, buttonCommand));
            }
        }

        ItemSpec icon = null;
        String iconRaw = section.getString("icon");
        if (iconRaw != null && !iconRaw.isBlank()) {
            icon = ItemSpec.parse(iconRaw, null, null, rejectCustomAsVanilla);
            if (icon == null) {
                plugin.getLogger().warning("Shop '" + shopId + "' icon could not resolve: " + iconRaw);
            }
        }
        if (icon == null) {
            if (type == ShopType.ACQUIRE && !acquireEntries.isEmpty()) {
                icon = acquireEntries.get(0).getItem();
            } else if (type == ShopType.SALE && !saleEntries.isEmpty()) {
                icon = saleEntries.get(0).getItem();
            }
        }
        if (icon == null) {
            icon = ItemSpec.parse("minecraft:barrier", null, null, rejectCustomAsVanilla);
        }

        plugin.getLogger().info("Shop '" + shopId + "': " + categories.size() + " category files, "
                + (type == ShopType.ACQUIRE ? acquireEntries.size() + " acquire items" : saleEntries.size() + " sale items") + ".");
        String backCommand = emptyToNull(section.getString("back-command"));
        return new Shop(shopId, type, title, icon, permission, dailyMoney, dailyItems, defaultItemDaily,
                acquireEntries, saleEntries, buttons, backCommand, null);
    }

    private List<CategoryFile> loadCategories(String shopId, File folder) {
        File[] files = folder.listFiles((dir, name) -> name.toLowerCase(Locale.ROOT).endsWith(".yml"));
        if (files == null || files.length == 0) {
            return Collections.emptyList();
        }
        List<CategoryFile> categories = new ArrayList<>();
        for (File file : files) {
            YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
            categories.add(new CategoryFile(file, yaml));
        }
        categories.sort(Comparator
                .comparingInt((CategoryFile c) -> c.yaml.getInt("order", Integer.MAX_VALUE))
                .thenComparing(c -> c.file.getName()));
        return categories;
    }

    private String emptyToNull(String value) {
        return value == null || value.isBlank() ? null : value;
    }

    public Shop getShop(String shopId) {
        return shopId == null ? null : shopsById.get(shopId);
    }

    public List<Shop> getShops() {
        return Collections.unmodifiableList(shops);
    }

    public List<Shop> getVisibleShops(Player player) {
        List<Shop> visible = new ArrayList<>();
        for (Shop shop : shops) {
            if (!hiddenShopIds.contains(shop.getId()) && shop.canUse(player)) {
                visible.add(shop);
            }
        }
        return visible;
    }

    public int count() {
        return shops.size();
    }

    private static final class CategoryFile {
        private final File file;
        private final YamlConfiguration yaml;

        private CategoryFile(File file, YamlConfiguration yaml) {
            this.file = file;
            this.yaml = yaml;
        }
    }
}
