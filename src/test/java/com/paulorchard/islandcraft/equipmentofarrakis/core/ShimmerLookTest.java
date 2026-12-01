package com.paulorchard.islandcraft.equipmentofarrakis.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class ShimmerLookTest {
    private static final ShimmerLook.Settings SETTINGS =
            new ShimmerLook.Settings(0.2F, 0.8F, 0.7F, 3.0F, 0.4F, 600, 120);

    private static ShimmerLook look(ShieldState shield, long now) {
        return ShimmerLook.of(shield.phase(now), shield.elapsed(now), shield.progress(now), SETTINGS);
    }

    @Test
    void breathesWithTheGlowWhileUp() {
        ShieldState shield = new ShieldState();
        shield.apply(ShieldSignal.UP, 0, 0, 0, 0);
        assertEquals(0.2F, look(shield, 0).wash(), 0.001F);
        assertEquals(0.8F * 0.6F, look(shield, 1500).band(), 0.001F);
        assertEquals(0.8F, look(shield, 3000).band(), 0.001F);
    }

    @Test
    void hitIsPaleAndStrongThenSettles() {
        ShieldState shield = new ShieldState();
        shield.apply(ShieldSignal.UP, 0, 0, 0, 0);
        shield.apply(ShieldSignal.HIT, 1000, 0, 150, 0);
        ShimmerLook start = look(shield, 1000);
        assertEquals(0.7F, start.wash(), 0.001F);
        assertEquals(1.0F, start.band(), 0.001F);
        assertEquals(1.0F, start.paleness(), 0.001F);
        assertEquals(0.0F, look(shield, 1150).paleness(), 0.001F);
        assertEquals(0.2F, look(shield, 1150).wash(), 0.001F);
    }

    @Test
    void goneWhileDroppedAndBack() {
        ShieldState shield = new ShieldState();
        shield.apply(ShieldSignal.UP, 0, 0, 0, 0);
        shield.apply(ShieldSignal.DROP, 100, 1000, 0, 0);
        assertFalse(look(shield, 600).visible());
        assertTrue(look(shield, 1100).visible());
    }

    @Test
    void breakFlashesFadesAndStops() {
        ShieldState shield = new ShieldState();
        shield.apply(ShieldSignal.UP, 0, 0, 0, 0);
        shield.apply(ShieldSignal.BREAK, 0, 0, 0, 600);
        assertEquals(1.0F, look(shield, 60).band(), 0.001F);
        assertTrue(look(shield, 400).band() < look(shield, 180).band());
        assertFalse(look(shield, 600).visible());
        assertFalse(look(shield, 5000).visible());
    }

    @Test
    void sweepRunsAlongTheItemAndRepeats() {
        assertEquals(0.0F, ShimmerLook.sweep(0, 0, 0, 0, 1.5F), 0.001F);
        assertEquals(1.0F, ShimmerLook.sweep(0.75F, 0.75F, 0, 0, 1.5F), 0.001F);
        // A point with the same coordinate moves further up the item as the phase grows.
        assertEquals(ShimmerLook.sweep(0, 0, 0, 0, 1.5F), ShimmerLook.sweep(0.375F, 0.375F, 0, 0.5F, 1.5F), 0.001F);
        assertEquals(0.5F, ShimmerLook.sweepPhase(2400, 1600), 0.001F);
        assertEquals(0.0F, ShimmerLook.sweepPhase(3200, 1600), 0.001F);
    }

    @Test
    void bodyStripeIsLevelAndTravelsTheChosenWay() {
        // Level: where the point is sideways makes no difference, only its height.
        assertEquals(Sweep.body(0, 1.2F, true).u(0, 0.6F, 0), Sweep.body(0, 1.2F, true).u(3, 0.6F, -2), 0.001F);
        // Half a sweep later the same coordinate is half a spacing higher, or lower when travelling down.
        assertEquals(Sweep.body(0, 1.2F, true).u(0, 0.5F, 0), Sweep.body(0.5F, 1.2F, true).u(0, 1.1F, 0), 0.001F);
        assertEquals(Sweep.body(0, 1.2F, false).u(0, 0.5F, 0), Sweep.body(0.5F, 1.2F, false).u(0, -0.1F, 0), 0.001F);
    }

    @Test
    void washSitsInTheMiddleOfTheStripeEverywhere() {
        assertEquals(0.5F, Sweep.flat().u(7, -3, 2), 0.001F);
        assertEquals(ShimmerLook.sweep(1, 2, 3, 0.25F, 1.2F), Sweep.item(0.25F, 1.2F).u(1, 2, 3), 0.001F);
    }
}
