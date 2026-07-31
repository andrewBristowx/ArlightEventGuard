package com.arlight.eventguard.policy;

import java.util.Locale;

public enum GuardAction {
    BLOCKS,
    ITEMS,
    ENTITIES,
    INTERACTIONS,
    PROJECTILES,
    COMMANDS,
    GENERATION;

    public static GuardAction parse(String value) {
        if (value == null) return null;
        try {
            return valueOf(value.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ignored) {
            return null;
        }
    }
}
