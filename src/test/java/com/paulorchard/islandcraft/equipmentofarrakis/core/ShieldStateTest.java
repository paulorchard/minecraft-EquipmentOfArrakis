package com.paulorchard.islandcraft.equipmentofarrakis.core;

import static com.paulorchard.islandcraft.equipmentofarrakis.core.ShieldState.Phase.BREAKING;
import static com.paulorchard.islandcraft.equipmentofarrakis.core.ShieldState.Phase.DROPPED;
import static com.paulorchard.islandcraft.equipmentofarrakis.core.ShieldState.Phase.HIT;
import static com.paulorchard.islandcraft.equipmentofarrakis.core.ShieldState.Phase.OFF;
import static com.paulorchard.islandcraft.equipmentofarrakis.core.ShieldState.Phase.UP;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ShieldStateTest {
    private final ShieldState shield = new ShieldState();

    @Test
    void offIgnoresHitShotAndBreak() {
        assertFalse(shield.hit(0, 150));
        assertFalse(shield.shot(0, 1000));
        assertFalse(shield.breakShield(0, 600));
        assertEquals(OFF, shield.phase(0));
    }

    @Test
    void hitPulsesThenReturnsToUp() {
        shield.on(0);
        assertTrue(shield.hit(1000, 150));
        assertEquals(HIT, shield.phase(1149));
        assertEquals(0.5F, shield.progress(1075), 0.001F);
        assertEquals(UP, shield.phase(1150));
        assertEquals(50, shield.elapsed(1200), "the steady pulse starts again where the hit ended");
    }

    @Test
    void shotDropsForOneSecondThenComesBack() {
        shield.on(0);
        shield.shot(100, 1000);
        assertEquals(DROPPED, shield.phase(1099));
        assertEquals(UP, shield.phase(1100));
    }

    @Test
    void anotherShotRestartsTheWait() {
        shield.on(0);
        shield.shot(100, 1000);
        assertTrue(shield.shot(900, 1000));
        assertEquals(DROPPED, shield.phase(1100));
        assertEquals(DROPPED, shield.phase(1899));
        assertEquals(UP, shield.phase(1900));
    }

    @Test
    void droppedTakesNoHitAndOnDoesNotCutTheWaitShort() {
        shield.on(0);
        shield.shot(100, 1000);
        assertFalse(shield.hit(200, 150));
        assertFalse(shield.on(300));
        assertEquals(DROPPED, shield.phase(400));
    }

    @Test
    void shotDuringAHitDrops() {
        shield.on(0);
        shield.hit(100, 150);
        shield.shot(120, 1000);
        assertEquals(DROPPED, shield.phase(300));
    }

    @Test
    void breakEndsOffAndIgnoresTriggersMeanwhile() {
        shield.on(0);
        assertTrue(shield.breakShield(100, 600));
        assertEquals(BREAKING, shield.phase(699));
        assertFalse(shield.hit(200, 150));
        assertFalse(shield.shot(200, 1000));
        assertFalse(shield.breakShield(200, 600));
        assertEquals(OFF, shield.phase(700));
        assertFalse(shield.hit(800, 150));
    }

    @Test
    void breakWorksWhileDroppedAndOnRaisesAgain() {
        shield.on(0);
        shield.shot(100, 1000);
        assertTrue(shield.breakShield(200, 600));
        assertTrue(shield.on(300));
        assertEquals(UP, shield.phase(5000));
    }

    @Test
    void offIsImmediate() {
        shield.on(0);
        shield.shot(100, 1000);
        shield.off(200);
        assertEquals(OFF, shield.phase(2000));
    }

    @Test
    void beingHeldBreaksARaisedOrDroppedShieldOnce() {
        for (boolean dropped : new boolean[] {false, true}) {
            ShieldState shield = new ShieldState();
            shield.on(0);
            if (dropped) shield.shot(10, 1000);
            org.junit.jupiter.api.Assertions.assertEquals(ShieldState.Hold.BROKE, shield.hold(true, 20, 600));
            org.junit.jupiter.api.Assertions.assertEquals(ShieldState.Hold.UNCHANGED, shield.hold(true, 70, 600));
            org.junit.jupiter.api.Assertions.assertEquals(BREAKING, shield.phase(70));
            org.junit.jupiter.api.Assertions.assertEquals(OFF, shield.phase(5000)); // a dropped shield does not come back
        }
    }

    @Test
    void aShieldThatIsOffStaysOffAndCannotBeRaisedWhileHeld() {
        ShieldState shield = new ShieldState();
        org.junit.jupiter.api.Assertions.assertEquals(ShieldState.Hold.NOTHING_TO_BREAK, shield.hold(true, 0, 600));
        org.junit.jupiter.api.Assertions.assertFalse(shield.on(10));
        org.junit.jupiter.api.Assertions.assertEquals(OFF, shield.phase(10));
        org.junit.jupiter.api.Assertions.assertEquals(ShieldState.Hold.RELEASED, shield.hold(false, 20, 600));
        org.junit.jupiter.api.Assertions.assertEquals(OFF, shield.phase(20)); // released alive: still off
        org.junit.jupiter.api.Assertions.assertTrue(shield.on(30));
    }

    @Test
    void anAttackThatEndsBeforeZeroLeavesTheShieldAlone() {
        ShieldState shield = new ShieldState();
        shield.on(0);
        org.junit.jupiter.api.Assertions.assertEquals(ShieldState.Hold.UNCHANGED, shield.hold(false, 3000, 600));
        org.junit.jupiter.api.Assertions.assertEquals(UP, shield.phase(3000));
    }
}
