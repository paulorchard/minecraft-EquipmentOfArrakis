package com.paulorchard.islandcraft.equipmentofarrakis.core;

import com.paulorchard.islandcraft.equipmentofarrakis.core.CutterFire.Event;
import com.paulorchard.islandcraft.equipmentofarrakis.core.CutterFire.Input;
import com.paulorchard.islandcraft.equipmentofarrakis.core.CutterFire.Step;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CutterRulesTest {
    private static Input in(boolean using, boolean alive, boolean holding, boolean battery, int charge) {
        return new Input(using, alive, holding, battery, charge);
    }

    @Test
    void needsABatteryWithEnoughCharge() {
        assertFalse(CutterRay.canStart(false, 100));
        assertFalse(CutterRay.canStart(true, CutterRay.MIN_CHARGE - 1));
        assertTrue(CutterRay.canStart(true, CutterRay.MIN_CHARGE));
    }

    @Test
    void startsOnlyWhenAllowedAndAsksForReleaseOtherwise() {
        CutterFire fire = new CutterFire();
        assertEquals(Event.NONE, fire.step(in(false, true, true, true, 100)).event());
        Step weak = fire.step(in(true, true, true, true, 4));
        assertEquals(Event.NONE, weak.event());
        assertTrue(weak.release());
        assertFalse(fire.active());
        assertEquals(Event.START, fire.step(in(true, true, true, true, 5)).event());
        assertTrue(fire.active());
        assertEquals(Event.NONE, fire.step(in(true, true, true, true, 5)).event());
    }

    @Test
    void stopsWithItsReason() {
        assertStop("released", in(false, true, true, true, 50), false);
        assertStop("put away", in(false, true, false, true, 50), false);
        assertStop("put away", in(true, true, false, true, 50), true);
        assertStop("dead", in(true, false, true, true, 50), false);
        assertStop("battery empty", in(true, true, true, true, 0), true);
        assertStop("battery removed", in(true, true, true, false, 0), true);
    }

    private static void assertStop(String reason, Input later, boolean release) {
        CutterFire fire = new CutterFire();
        fire.step(in(true, true, true, true, 50));
        Step step = fire.step(later);
        assertEquals(Event.STOP, step.event());
        assertEquals(reason, step.reason());
        assertEquals(release, step.release());
        assertFalse(fire.active());
        assertEquals(Event.NONE, fire.step(in(false, true, true, true, 50)).event());
    }

    @Test
    void fivePointsEachSecondAsWholePoints() {
        CutterPower power = new CutterPower(CutterRay.DRAIN_PER_SECOND);
        int taken = 0;
        for (int tick = 1; tick <= 20; tick++) {
            int now = power.tick();
            assertTrue(now == 0 || tick % 4 == 0, "a point only every 4th tick, got one at " + tick);
            taken += now;
        }
        assertEquals(5, taken);
        for (int tick = 0; tick < 200; tick++) taken += power.tick();
        assertEquals(55, taken);
        power.reset();
        assertEquals(0, power.tick());
    }

    @Test
    void aFullBatteryLastsTwentySeconds() {
        CutterPower power = new CutterPower(CutterRay.DRAIN_PER_SECOND);
        int charge = 100;
        int ticks = 0;
        while (charge > 0) {
            charge -= power.tick();
            ticks++;
        }
        assertEquals(400, ticks);
    }

    @Test
    void miningAddsProgressAndBreaksAtOne() {
        CutterMining<String> mining = new CutterMining<>();
        // Stone with an iron pickaxe: 6 / 1.5 / 30 = 0.1333 a tick, 8 ticks.
        float perTick = 6f / 1.5f / 30f;
        int ticks = 0;
        boolean broke = false;
        while (!broke && ticks < 50) {
            broke = mining.tick("stone", perTick);
            ticks++;
        }
        assertTrue(broke);
        assertEquals(8, ticks);
        assertEquals(8, mining.lastTicks());
        assertNull(mining.target());
        assertEquals(-1, mining.stage());
    }

    @Test
    void anotherTargetOrNothingStartsOver() {
        CutterMining<String> mining = new CutterMining<>();
        mining.tick("a", 0.3f);
        mining.tick("a", 0.3f);
        assertEquals(6, mining.stage());
        mining.tick("b", 0.3f);
        assertEquals(1, mining.ticks());
        assertEquals(3, mining.stage());
        assertFalse(mining.tick(null, 0));
        assertEquals(-1, mining.stage());
        mining.tick("b", 0.5f);
        assertFalse(mining.tick("b", 0f), "a block that cannot be mined resets");
        assertEquals(0, mining.ticks());
    }
}
