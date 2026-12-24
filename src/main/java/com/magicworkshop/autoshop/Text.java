package com.magicworkshop.autoshop;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

public final class Text {

    private static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.builder()
            .character('&')
            .hexCharacter('#')
            .hexColors()
            .build();
    private static final MiniMessage MINI_MESSAGE = MiniMessage.miniMessage();

    private Text() {
    }

    public static Component parse(String raw) {
        if (raw == null) {
            return Component.empty();
        }
        String value = raw.replace('§', '&');
        if (value.indexOf('<') >= 0) {
            try {
                return noItalic(MINI_MESSAGE.deserialize(value));
            } catch (Throwable ignored) {
                // Fall through to the legacy parser.
            }
        }
        try {
            return noItalic(LEGACY.deserialize(value));
        } catch (Throwable ignored) {
            return Component.text(raw).decoration(TextDecoration.ITALIC, false);
        }
    }

    private static Component noItalic(Component component) {
        if (component.children().isEmpty()) {
            return component.decoration(TextDecoration.ITALIC, false);
        }
        List<Component> children = new ArrayList<>(component.children().size());
        for (Component child : component.children()) {
            children.add(noItalic(child));
        }
        return component.children(children).decoration(TextDecoration.ITALIC, false);
    }

    public static List<Component> parseList(List<String> lines) {
        if (lines == null || lines.isEmpty()) {
            return Collections.emptyList();
        }
        List<Component> result = new ArrayList<>(lines.size());
        for (String line : lines) {
            result.add(parse(line));
        }
        return result;
    }

    public static String apply(String template, Map<String, String> placeholders) {
        if (template == null) {
            return "";
        }
        String result = template;
        if (placeholders != null) {
            for (Map.Entry<String, String> entry : placeholders.entrySet()) {
                result = result.replace("{" + entry.getKey() + "}", entry.getValue() == null ? "" : entry.getValue());
            }
        }
        return result;
    }
}
