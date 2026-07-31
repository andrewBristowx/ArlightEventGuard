package com.arlight.eventguard.policy;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.FileConfiguration;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

public final class PolicyManager {
    private final List<WorldPolicy> configured = new ArrayList<>();
    private final Map<String, WorldPolicy> runtime = new LinkedHashMap<>();

    public synchronized void load(FileConfiguration config) {
        configured.clear();
        ConfigurationSection worlds = config.getConfigurationSection("worlds");
        if (worlds == null) return;
        for (String pattern : worlds.getKeys(false)) {
            ConfigurationSection section = worlds.getConfigurationSection(pattern);
            if (section == null) continue;
            boolean enabled = section.getBoolean("enabled", true);
            boolean defaultAllow = !"DENY".equalsIgnoreCase(section.getString("default", "ALLOW"));
            boolean allowVanilla = section.getBoolean("allow-vanilla", true);
            String bypass = section.getString("bypass-permission", "arlighteventguard.bypass");
            Set<String> ignored = new LinkedHashSet<>(section.getStringList("ignored-mods"));
            configured.add(new WorldPolicy(pattern, enabled, defaultAllow, allowVanilla, bypass,
                    ignored, readActions(section.getConfigurationSection("allow")),
                    readActions(section.getConfigurationSection("deny"))));
        }
        configured.sort((a, b) -> Integer.compare(specificity(b.worldPattern()), specificity(a.worldPattern())));
    }

    public synchronized Optional<WorldPolicy> policyFor(String worldName) {
        String key = normalize(worldName);
        WorldPolicy temporary = runtime.get(key);
        if (temporary != null) return Optional.of(temporary);
        return configured.stream().filter(policy -> policy.matches(key)).findFirst();
    }

    public synchronized boolean permits(String worldName, String namespace, GuardAction action) {
        return policyFor(worldName).map(policy -> policy.permits(namespace, action)).orElse(true);
    }

    public synchronized void registerRuntime(String worldName, WorldPolicy policy) {
        if (worldName == null || worldName.isBlank() || policy == null) return;
        runtime.put(normalize(worldName), policy);
    }

    public synchronized void unregisterRuntime(String worldName) {
        runtime.remove(normalize(worldName));
    }

    public synchronized List<WorldPolicy> policies() {
        List<WorldPolicy> values = new ArrayList<>(configured);
        values.addAll(runtime.values());
        return List.copyOf(values);
    }

    private static Map<String, EnumSet<GuardAction>> readActions(ConfigurationSection section) {
        Map<String, EnumSet<GuardAction>> result = new LinkedHashMap<>();
        if (section == null) return result;
        for (String namespace : section.getKeys(false)) {
            EnumSet<GuardAction> actions = EnumSet.noneOf(GuardAction.class);
            for (String raw : section.getStringList(namespace)) {
                GuardAction action = GuardAction.parse(raw);
                if (action != null) actions.add(action);
            }
            result.put(normalize(namespace), actions);
        }
        return result;
    }

    private static int specificity(String pattern) {
        int wildcards = 0;
        for (char c : pattern.toCharArray()) if (c == '*' || c == '?') wildcards++;
        return pattern.length() * 10 - wildcards * 1000;
    }

    private static String normalize(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }
}
