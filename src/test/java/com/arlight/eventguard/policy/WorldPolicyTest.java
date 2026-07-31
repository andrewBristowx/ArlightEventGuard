package com.arlight.eventguard.policy;

import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WorldPolicyTest {
    @Test
    void denyByDefaultStillAllowsTechnicalMods() {
        WorldPolicy policy = new WorldPolicy("eventos", true, false, true,
                "bypass", Set.of("curios", "neoforge"), Map.of(), Map.of());
        assertTrue(policy.permits("minecraft", GuardAction.ITEMS));
        assertTrue(policy.permits("curios", GuardAction.INTERACTIONS));
        assertFalse(policy.permits("examplemod", GuardAction.ITEMS));
    }

    @Test
    void wildcardGenerationDenyWinsOverDefaultAllow() {
        WorldPolicy policy = new WorldPolicy("bingo_*", true, true, true,
                "bypass", Set.of("arlightbosses"), Map.of(),
                Map.of("*", EnumSet.of(GuardAction.GENERATION)));
        assertTrue(policy.matches("bingo_arena_2"));
        assertFalse(policy.permits("dungeons_arise", GuardAction.GENERATION));
        assertTrue(policy.permits("dungeons_arise", GuardAction.ENTITIES));
        assertTrue(policy.permits("arlightbosses", GuardAction.GENERATION));
    }

    @Test
    void explicitDenyHasPriorityOverAllow() {
        WorldPolicy policy = new WorldPolicy("eventos", true, false, false,
                "bypass", Set.of(),
                Map.of("example", EnumSet.of(GuardAction.ITEMS)),
                Map.of("example", EnumSet.of(GuardAction.ITEMS)));
        assertFalse(policy.permits("example", GuardAction.ITEMS));
    }
}
