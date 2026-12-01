package com.paulorchard.islandcraft.equipmentofarrakis.core;

import static com.paulorchard.islandcraft.equipmentofarrakis.core.ShieldState.Phase.BREAKING;
import static com.paulorchard.islandcraft.equipmentofarrakis.core.ShieldState.Phase.DROPPED;
import static com.paulorchard.islandcraft.equipmentofarrakis.core.ShieldState.Phase.HIT;
import static com.paulorchard.islandcraft.equipmentofarrakis.core.ShieldState.Phase.OFF;
import static com.paulorchard.islandcraft.equipmentofarrakis.core.ShieldState.Phase.UP;
import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class ShieldStateTest {
    private final ShieldState shield = new ShieldState();

    private void signal(ShieldSignal signal, long now) {
        shield.apply(signal, now, 1000, 150, 600);
    }

    @Test
    void offUntilTold() {
        assertEquals(OFF, shield.phase(0));
    }

    @Test
    void hitPulsesThenReturnsToUp() {
        signal(ShieldSignal.UP, 0);
        signal(ShieldSignal.HIT, 1000);
        assertEquals(HIT, shield.phase(1149));
        assertEquals(0.5F, shield.progress(1075), 0.001F);
        assertEquals(UP, shield.phase(1150));
        assertEquals(50, shield.elapsed(1200), "the steady pulse starts again where the hit ended");
    }

    @Test
    void anotherDropRestartsTheWait() {
        signal(ShieldSignal.UP, 0);
        signal(ShieldSignal.DROP, 100);
        signal(ShieldSignal.DROP, 900);
        assertEquals(DROPPED, shield.phase(1899));
        assertEquals(UP, shield.phase(1900));
    }

    @Test
    void upEndsADropEarlyButDoesNotRestartTheBreathing() {
        signal(ShieldSignal.UP, 0);
        signal(ShieldSignal.UP, 500);
        assertEquals(700, shield.elapsed(700));
        signal(ShieldSignal.DROP, 800);
        signal(ShieldSignal.UP, 900);
        assertEquals(UP, shield.phase(900));
    }

    @Test
    void breakEndsOffAndUpDuringItRaisesAgain() {
        signal(ShieldSignal.UP, 0);
        signal(ShieldSignal.BREAK, 100);
        assertEquals(BREAKING, shield.phase(699));
        assertEquals(OFF, shield.phase(700));
        signal(ShieldSignal.BREAK, 1000);
        signal(ShieldSignal.UP, 1100);
        assertEquals(UP, shield.phase(5000));
    }

    @Test
    void offIsImmediate() {
        signal(ShieldSignal.UP, 0);
        signal(ShieldSignal.DROP, 100);
        signal(ShieldSignal.OFF, 200);
        assertEquals(OFF, shield.phase(2000));
    }
}
