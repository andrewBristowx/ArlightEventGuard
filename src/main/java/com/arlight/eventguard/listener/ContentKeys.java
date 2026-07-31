package com.arlight.eventguard.listener;

import org.bukkit.Keyed;
import org.bukkit.NamespacedKey;

final class ContentKeys {
    private ContentKeys() { }

    static String full(Keyed keyed) {
        if (keyed == null) return "minecraft:unknown";
        NamespacedKey key = keyed.getKey();
        return key == null ? "minecraft:unknown" : key.toString();
    }

    static String namespace(Keyed keyed) {
        if (keyed == null || keyed.getKey() == null) return "minecraft";
        return keyed.getKey().getNamespace();
    }

    static String commandNamespace(String message) {
        if (message == null) return "minecraft";
        String command = message.startsWith("/") ? message.substring(1) : message;
        int space = command.indexOf(' ');
        if (space >= 0) command = command.substring(0, space);
        int colon = command.indexOf(':');
        return colon <= 0 ? "minecraft" : command.substring(0, colon).toLowerCase();
    }
}
