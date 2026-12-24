package com.magicworkshop.autoshop;

import net.kyori.adventure.text.Component;
import org.bukkit.command.CommandSender;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

public final class Messages {

    private final AutoShopPlugin plugin;
    private final File file;
    private YamlConfiguration configuration;

    public Messages(AutoShopPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "messages.yml");
        reload();
    }

    public void reload() {
        if (!file.exists()) {
            plugin.saveResource("messages.yml", false);
        }
        configuration = YamlConfiguration.loadConfiguration(file);
    }

    public String get(String key) {
        String value = configuration.getString(key);
        return value == null ? key : value;
    }

    public String get(String key, Map<String, String> placeholders) {
        return Text.apply(get(key), placeholders);
    }

    public List<String> getLines(String key, Map<String, String> placeholders) {
        List<String> lines = configuration.getStringList(key);
        if (lines.isEmpty()) {
            List<String> fallback = new ArrayList<>();
            fallback.add(get(key, placeholders));
            return fallback;
        }
        List<String> result = new ArrayList<>(lines.size());
        for (String line : lines) {
            result.add(Text.apply(line, placeholders));
        }
        return result;
    }

    public void send(CommandSender sender, String key, Map<String, String> placeholders) {
        if (sender == null) {
            return;
        }
        String message = get("prefix") + get(key, placeholders);
        if (sender instanceof Player) {
            sender.sendMessage(Text.parse(message));
        } else {
            sender.sendMessage(Text.apply(message, null));
        }
    }

    /**
     * Sends a message whose placeholder is a real Adventure component.
     * This is used for item names so clients can localize vanilla items
     * (for example, "淡蓝色染色玻璃") instead of seeing a raw material id.
     */
    public void sendWithComponent(CommandSender sender, String key, Map<String, String> placeholders,
                                  String componentPlaceholder, Component component) {
        if (sender == null) {
            return;
        }
        String template = Text.apply(get("prefix") + get(key), placeholders);
        String token = "{" + componentPlaceholder + "}";
        String[] parts = template.split(Pattern.quote(token), -1);
        Component result = Component.empty();
        for (int i = 0; i < parts.length; i++) {
            if (i > 0) {
                result = result.append(component);
            }
            result = result.append(Text.parse(parts[i]));
        }
        sender.sendMessage(result);
    }
}
