package com.arlight.eventguard.policy;

import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

public final class WorldPolicy {
    private final String worldPattern;
    private final Pattern matcher;
    private final boolean enabled;
    private final boolean defaultAllow;
    private final boolean allowVanilla;
    private final String bypassPermission;
    private final Set<String> ignoredMods;
    private final Map<String, EnumSet<GuardAction>> allowed;
    private final Map<String, EnumSet<GuardAction>> denied;

    public WorldPolicy(String worldPattern, boolean enabled, boolean defaultAllow,
                       boolean allowVanilla, String bypassPermission, Set<String> ignoredMods,
                       Map<String, EnumSet<GuardAction>> allowed,
                       Map<String, EnumSet<GuardAction>> denied) {
        this.worldPattern = normalize(worldPattern);
        this.matcher = Pattern.compile(globToRegex(this.worldPattern), Pattern.CASE_INSENSITIVE);
        this.enabled = enabled;
        this.defaultAllow = defaultAllow;
        this.allowVanilla = allowVanilla;
        this.bypassPermission = bypassPermission == null || bypassPermission.isBlank()
                ? "arlighteventguard.bypass" : bypassPermission.trim();
        this.ignoredMods = Set.copyOf(ignoredMods.stream().map(WorldPolicy::normalize).toList());
        this.allowed = immutableCopy(allowed);
        this.denied = immutableCopy(denied);
    }

    public boolean matches(String worldName) {
        return worldName != null && matcher.matcher(worldName).matches();
    }

    public boolean permits(String namespace, GuardAction action) {
        if (!enabled || action == null) return true;
        String mod = normalize(namespace);
        if (mod.isBlank()) mod = "minecraft";
        if (ignoredMods.contains(mod)) return true;
        if (allowVanilla && mod.equals("minecraft")) return true;
        if (contains(denied, mod, action) || contains(denied, "*", action)) return false;
        if (contains(allowed, mod, action) || contains(allowed, "*", action)) return true;
        return defaultAllow;
    }

    public String worldPattern() { return worldPattern; }
    public boolean enabled() { return enabled; }
    public boolean defaultAllow() { return defaultAllow; }
    public boolean allowVanilla() { return allowVanilla; }
    public String bypassPermission() { return bypassPermission; }
    public Set<String> ignoredMods() { return ignoredMods; }
    public Map<String, EnumSet<GuardAction>> allowed() { return immutableCopy(allowed); }
    public Map<String, EnumSet<GuardAction>> denied() { return immutableCopy(denied); }

    private static boolean contains(Map<String, EnumSet<GuardAction>> map,
                                    String namespace, GuardAction action) {
        EnumSet<GuardAction> actions = map.get(namespace);
        return actions != null && actions.contains(action);
    }

    private static Map<String, EnumSet<GuardAction>> immutableCopy(
            Map<String, EnumSet<GuardAction>> source) {
        Map<String, EnumSet<GuardAction>> copy = new LinkedHashMap<>();
        if (source != null) source.forEach((key, actions) -> copy.put(normalize(key),
                actions == null || actions.isEmpty()
                        ? EnumSet.noneOf(GuardAction.class) : EnumSet.copyOf(actions)));
        return Map.copyOf(copy);
    }

    private static String globToRegex(String glob) {
        StringBuilder out = new StringBuilder("^");
        for (char c : glob.toCharArray()) {
            if (c == '*') out.append(".*");
            else if (c == '?') out.append('.');
            else if ("\\.[]{}()+-^$|".indexOf(c) >= 0) out.append('\\').append(c);
            else out.append(c);
        }
        return out.append('$').toString();
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }
}
