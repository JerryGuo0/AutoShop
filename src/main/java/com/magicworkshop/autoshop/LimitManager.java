package com.magicworkshop.autoshop;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Per-player, per-shop daily acquisition statistics stored in data.yml.
 * A player's counters reset automatically when the local date changes.
 */
public final class LimitManager {

    private final AutoShopPlugin plugin;
    private final File file;
    private final Map<UUID, Map<String, ShopData>> players = new HashMap<>();

    public LimitManager(AutoShopPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "data.yml");
    }

    public void load() {
        players.clear();
        if (!file.exists()) {
            return;
        }
        YamlConfiguration configuration = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection playersSection = configuration.getConfigurationSection("players");
        if (playersSection == null) {
            return;
        }
        for (String uuidString : playersSection.getKeys(false)) {
            UUID uuid;
            try {
                uuid = UUID.fromString(uuidString);
            } catch (IllegalArgumentException ignored) {
                continue;
            }
            ConfigurationSection shopsSection = playersSection.getConfigurationSection(uuidString);
            if (shopsSection == null) {
                continue;
            }
            Map<String, ShopData> shopMap = new HashMap<>();
            for (String shopId : shopsSection.getKeys(false)) {
                ConfigurationSection section = shopsSection.getConfigurationSection(shopId);
                if (section == null) {
                    continue;
                }
                ShopData data = new ShopData();
                try {
                    data.date = LocalDate.parse(section.getString("date", today().toString()));
                } catch (Exception ignored) {
                    data.date = today();
                }
                data.money = section.getDouble("money", 0);
                data.items = section.getInt("items", 0);
                ConfigurationSection counts = section.getConfigurationSection("item-counts");
                if (counts != null) {
                    for (String itemKey : counts.getKeys(false)) {
                        data.itemCounts.put(itemKey, counts.getInt(itemKey, 0));
                    }
                }
                shopMap.put(shopId, data);
            }
            players.put(uuid, shopMap);
        }
    }

    public void save() {
        YamlConfiguration configuration = new YamlConfiguration();
        for (Map.Entry<UUID, Map<String, ShopData>> playerEntry : players.entrySet()) {
            for (Map.Entry<String, ShopData> shopEntry : playerEntry.getValue().entrySet()) {
                ShopData data = shopEntry.getValue();
                String path = "players." + playerEntry.getKey() + "." + shopEntry.getKey();
                configuration.set(path + ".date", data.date.toString());
                configuration.set(path + ".money", data.money);
                configuration.set(path + ".items", data.items);
                configuration.set(path + ".item-counts", new LinkedHashMap<>(data.itemCounts));
            }
        }
        try {
            configuration.save(file);
        } catch (IOException exception) {
            plugin.getLogger().warning("Could not save data.yml: " + exception.getMessage());
        }
    }

    public double getMoneySpent(UUID playerId, String shopId) {
        return dataFor(playerId, shopId).money;
    }

    public int getItemsSold(UUID playerId, String shopId) {
        return dataFor(playerId, shopId).items;
    }

    public int getItemCount(UUID playerId, String shopId, String itemKey) {
        return dataFor(playerId, shopId).itemCounts.getOrDefault(itemKey, 0);
    }

    public void record(UUID playerId, String shopId, Map<String, Integer> soldItems, int totalItems, double money) {
        ShopData data = dataFor(playerId, shopId);
        data.money += money;
        data.items += totalItems;
        for (Map.Entry<String, Integer> entry : soldItems.entrySet()) {
            data.itemCounts.merge(entry.getKey(), entry.getValue(), Integer::sum);
        }
        save();
    }

    private ShopData dataFor(UUID playerId, String shopId) {
        Map<String, ShopData> shops = players.computeIfAbsent(playerId, ignored -> new HashMap<>());
        ShopData data = shops.computeIfAbsent(shopId, ignored -> new ShopData());
        if (data.date == null || !data.date.equals(today())) {
            data.date = today();
            data.money = 0;
            data.items = 0;
            data.itemCounts.clear();
        }
        return data;
    }

    private LocalDate today() {
        return LocalDate.now();
    }

    private static final class ShopData {
        private LocalDate date = LocalDate.now();
        private double money;
        private int items;
        private final Map<String, Integer> itemCounts = new HashMap<>();
    }
}
