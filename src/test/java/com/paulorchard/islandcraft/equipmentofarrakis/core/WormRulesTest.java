package com.paulorchard.islandcraft.equipmentofarrakis.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class WormRulesTest {
    @Test
    void onlyTheFullCutIsZeroSpeed() {
        assertFalse(WormRules.slowedToZero(0));
        assertFalse(WormRules.slowedToZero(-0.5));
        assertFalse(WormRules.slowedToZero(-79.0 / 80)); // the last tick of the 4 s slowdown but one
        assertTrue(WormRules.slowedToZero(-1));
    }

    @Test
    void theDeathViewHidesEveryLayerButChat() {
        assertTrue(WormRules.hidesHudLayer(true, "minecraft:hotbar"));
        assertTrue(WormRules.hidesHudLayer(true, "islandcraft_equipmentofarrakis:shield_glow"));
        assertTrue(WormRules.hidesHudLayer(true, "othermod:chat"));
        assertFalse(WormRules.hidesHudLayer(true, "minecraft:chat"));
        assertFalse(WormRules.hidesHudLayer(false, "minecraft:hotbar"));
    }

    @Test
    void ownGearGoesWithTheCameraAlone() {
        assertTrue(WormRules.hidesGear(true, true, false, 0));
        assertFalse(WormRules.hidesGear(true, false, true, -1));
    }

    @Test
    void anothersGearNeedsBothInvisibleAndHeld() {
        assertTrue(WormRules.hidesGear(false, false, true, -1));
        assertFalse(WormRules.hidesGear(false, false, true, 0)); // an invisibility potion
        assertFalse(WormRules.hidesGear(false, false, true, -0.9));
        assertFalse(WormRules.hidesGear(false, false, false, -1));
        assertFalse(WormRules.hidesGear(false, true, false, 0)); // the viewer's own death view
    }

    @Test
    void theBodyStaysUnlessUnseenOrAskedAway() {
        assertEquals(WormRules.Draw.NORMAL, WormRules.draw(false, true, true));
        assertEquals(WormRules.Draw.NO_GEAR, WormRules.draw(true, false, false));
        assertEquals(WormRules.Draw.NOTHING, WormRules.draw(true, true, false));
        assertEquals(WormRules.Draw.NOTHING, WormRules.draw(true, false, true));
    }
}
