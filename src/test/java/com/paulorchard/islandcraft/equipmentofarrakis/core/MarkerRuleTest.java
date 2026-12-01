package com.paulorchard.islandcraft.equipmentofarrakis.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MarkerRuleTest {
    @Test
    void wantedOnlyWhenUpAndNotDropped() {
        assertTrue(MarkerRule.wanted(ShieldRules.Mode.UP, 0));
        assertFalse(MarkerRule.wanted(ShieldRules.Mode.UP, 1));
        assertFalse(MarkerRule.wanted(ShieldRules.Mode.UP, 20));
        assertFalse(MarkerRule.wanted(ShieldRules.Mode.OFF, 0));
        assertFalse(MarkerRule.wanted(ShieldRules.Mode.WAITING, 0));
    }

    @Test
    void refreshedOnlyWhenRunningLow() {
        assertTrue(MarkerRule.needsRefresh(-1));
        assertTrue(MarkerRule.needsRefresh(MarkerRule.REFRESH_BELOW_TICKS - 1));
        assertFalse(MarkerRule.needsRefresh(MarkerRule.REFRESH_BELOW_TICKS));
        assertFalse(MarkerRule.needsRefresh(MarkerRule.DURATION_TICKS));
    }

    @Test
    void aRefreshEveryHundredsOfTicks() {
        int remaining = MarkerRule.DURATION_TICKS;
        int refreshes = 0;
        for (int tick = 0; tick < 6000; tick++) {
            if (MarkerRule.needsRefresh(remaining)) {
                remaining = MarkerRule.DURATION_TICKS;
                refreshes++;
            }
            remaining--;
        }
        assertEquals(14, refreshes);
    }

    @Test
    void theRulesStayLockedToTheMarker() {
        // The marker follows the same two facts the protection does: mode UP and no drop.
        ShieldRules rules = new ShieldRules((s, f, t, n, r) -> {});
        assertFalse(MarkerRule.wanted(rules.mode(), rules.dropped(0)));
    }
}
