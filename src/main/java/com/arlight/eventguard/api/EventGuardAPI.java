package com.arlight.eventguard.api;

import com.arlight.eventguard.policy.GuardAction;
import com.arlight.eventguard.policy.PolicyManager;
import com.arlight.eventguard.policy.WorldPolicy;

public final class EventGuardAPI {
    private static volatile PolicyManager manager;

    private EventGuardAPI() { }

    public static void initialize(PolicyManager value) {
        manager = value;
    }

    public static void shutdown() {
        manager = null;
    }

    public static boolean isAllowed(String worldName, String namespace, GuardAction action) {
        PolicyManager current = manager;
        return current == null || current.permits(worldName, namespace, action);
    }

    public static void protectWorld(String worldName, WorldPolicy policy) {
        PolicyManager current = manager;
        if (current != null) current.registerRuntime(worldName, policy);
    }

    public static void releaseWorld(String worldName) {
        PolicyManager current = manager;
        if (current != null) current.unregisterRuntime(worldName);
    }
}
