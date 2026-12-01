package com.paulorchard.islandcraft.equipmentofarrakis.core;

import static com.paulorchard.islandcraft.equipmentofarrakis.core.ShieldRules.Mode.OFF;
import static com.paulorchard.islandcraft.equipmentofarrakis.core.ShieldRules.Mode.UP;
import static com.paulorchard.islandcraft.equipmentofarrakis.core.ShieldRules.Mode.WAITING;
import static com.paulorchard.islandcraft.equipmentofarrakis.core.ShieldRules.Refusal;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class ShieldRulesTest {
    private static final class Cell implements Battery {
        int charge = 100;
        int writes;

        @Override
        public BatterySpec spec() {
            return BatterySpec.SHIELD_BATTERY;
        }

        @Override
        public int charge() {
            return charge;
        }

        @Override
        public void charge(int next) {
            if (next != charge) writes++;
            charge = next;
        }
    }

    private final List<ShieldSignal> signals = new ArrayList<>();
    private final ShieldRules rules = new ShieldRules((signal, from, to, ticks, reason) -> {
        if (signal != null) signals.add(signal);
    });
    private final Cell cell = new Cell();
    private boolean shield = true;
    private Battery battery = cell;
    private boolean swapped;
    private boolean spectator;
    private boolean held;
    private long now = 1000;

    private ShieldRules.Wearer wearer() {
        return new ShieldRules.Wearer(shield, battery, swapped, spectator, held);
    }

    private void run(int ticks) {
        for (int i = 0; i < ticks; i++) rules.tick(++now, wearer());
    }

    private Refusal press() {
        return rules.toggle(now, wearer(), "key");
    }

    private void drain(int amount) {
        assertTrue(rules.drain(now, amount, wearer(), "test"));
    }

    @Test
    void theKeyTogglesAFullShield() {
        assertNull(press());
        assertEquals(UP, rules.mode());
        assertNull(press());
        assertEquals(OFF, rules.mode());
        assertEquals(List.of(ShieldSignal.UP, ShieldSignal.OFF), signals);
    }

    @Test
    void eachReasonToRefuse() {
        spectator = true;
        assertEquals(Refusal.SPECTATOR, press());
        spectator = false;
        shield = false;
        assertEquals(Refusal.NO_SHIELD, press());
        shield = true;
        battery = null;
        assertEquals(Refusal.NO_BATTERY, press());
        battery = cell;
        held = true;
        assertEquals(Refusal.HELD, press());
        held = false;
        cell.charge = 99;
        assertEquals(Refusal.NOT_FULL, press());
        cell.charge = 100;
        assertNull(press());
        assertEquals(Refusal.ALREADY_ON, rules.on(now, wearer(), "command"));
    }

    @Test
    void rechargeWaitsASecondThenGivesTenASecond() {
        drain(50);
        run(20);
        assertEquals(50, cell.charge);
        run(20);
        assertEquals(60, cell.charge);
        run(80);
        assertEquals(100, cell.charge);
    }

    @Test
    void theBatteryIsWrittenOncePerPointAndNotWhenIdle() {
        drain(10);
        cell.writes = 0;
        run(200);
        assertEquals(10, cell.writes);
    }

    @Test
    void anotherDrainRestartsTheDelayAndShowsAHitWhileUp() {
        press();
        drain(10);
        run(15);
        drain(10);
        run(20);
        assertEquals(80, cell.charge);
        assertEquals(List.of(ShieldSignal.UP, ShieldSignal.HIT, ShieldSignal.HIT), signals);
    }

    @Test
    void aDrainWhileOffTakesPowerQuietly() {
        drain(30);
        assertEquals(70, cell.charge);
        assertTrue(signals.isEmpty());
    }

    @Test
    void noBatteryNothingToDrain() {
        battery = null;
        assertFalse(rules.drain(now, 10, wearer(), "test"));
        assertFalse(rules.setCharge(now, 10, wearer(), "test"));
    }

    @Test
    void drainedToZeroItShattersAndReturnsWhenFull() {
        press();
        drain(100);
        assertEquals(WAITING, rules.mode());
        run(21 + 198);
        assertEquals(WAITING, rules.mode());
        run(2);
        assertEquals(UP, rules.mode());
        assertEquals(List.of(ShieldSignal.UP, ShieldSignal.BREAK, ShieldSignal.UP), signals);
    }

    @Test
    void settingTheChargeToZeroShattersToo() {
        press();
        rules.setCharge(now, 0, wearer(), "test");
        assertEquals(WAITING, rules.mode());
    }

    @Test
    void theKeyWhileWaitingSwitchesOffForGood() {
        press();
        drain(100);
        assertNull(press());
        assertEquals(OFF, rules.mode());
        run(400);
        assertEquals(OFF, rules.mode());
        assertEquals(100, cell.charge);
    }

    @Test
    void aShotDropsForASecondAndAnotherRestartsIt() {
        press();
        assertTrue(rules.shot(now, wearer(), "test"));
        run(15);
        assertTrue(rules.shot(now, wearer(), "test"));
        run(19);
        assertEquals(1, rules.dropped(now));
        run(1);
        assertEquals(0, rules.dropped(now));
        assertEquals(List.of(ShieldSignal.UP, ShieldSignal.DROP, ShieldSignal.DROP, ShieldSignal.UP), signals);
    }

    @Test
    void aDroppedShieldShowsNoHit() {
        press();
        rules.shot(now, wearer(), "test");
        signals.clear();
        drain(10);
        assertTrue(signals.isEmpty());
        assertEquals(90, cell.charge);
    }

    @Test
    void removingEitherItemIsOffAtOnceWithNothingPending() {
        for (boolean removeShield : new boolean[] {true, false}) {
            shield = true;
            battery = cell;
            cell.charge = 100;
            press();
            drain(100);
            signals.clear();
            if (removeShield) shield = false;
            else battery = null;
            run(1);
            assertEquals(OFF, rules.mode());
            assertEquals(List.of(ShieldSignal.OFF), signals);
            shield = true;
            battery = cell;
            run(300);
            assertEquals(OFF, rules.mode());
        }
    }

    @Test
    void anItemSwappedForAnotherIsAlsoRemoval() {
        press();
        swapped = true;
        run(1);
        assertEquals(OFF, rules.mode());
    }

    @Test
    void deathOrLogoutIsOffWithNothingPending() {
        press();
        drain(100);
        rules.reset("death");
        assertEquals(OFF, rules.mode());
        run(300);
        assertEquals(OFF, rules.mode());
        assertEquals(100, cell.charge);
    }

    @Test
    void theHoldShattersARaisedShieldAndEmptiesTheBattery() {
        press();
        held = true;
        run(1);
        assertEquals(WAITING, rules.mode());
        assertEquals(0, cell.charge);
        run(400);
        assertEquals(100, cell.charge, "it recharges while held");
        assertEquals(WAITING, rules.mode(), "but nothing returns while held");
        assertEquals(Refusal.HELD, rules.on(now, wearer(), "command"));
    }

    @Test
    void releasedAliveItReturnsWhenFullAfterAMoment() {
        press();
        held = true;
        run(400);
        held = false;
        run(1);
        assertEquals(WAITING, rules.mode());
        run(ShieldRules.RELEASE_GRACE_TICKS - 1);
        assertEquals(WAITING, rules.mode());
        run(1);
        assertEquals(UP, rules.mode());
    }

    @Test
    void nothingReturnsBetweenTheReleaseAndTheKill() {
        press();
        held = true;
        run(400);
        held = false;
        run(1);
        rules.reset("death");
        run(100);
        assertEquals(OFF, rules.mode());
    }

    @Test
    void theHoldEmptiesAWaitingShieldsBatteryAndLeavesAnOffOneAlone() {
        press();
        drain(100);
        run(100);
        held = true;
        run(1);
        assertEquals(0, cell.charge);
        assertEquals(WAITING, rules.mode());

        held = false;
        press();
        assertEquals(OFF, rules.mode());
        cell.charge = 100;
        signals.clear();
        held = true;
        run(1);
        assertEquals(100, cell.charge);
        assertTrue(signals.isEmpty());
    }

    @Test
    void theKeyJustAsTheHoldStartsIsRefused() {
        held = true;
        assertEquals(Refusal.HELD, press());
    }

    @Test
    void onlyARaisedShieldThatIsNotDroppedProtects() {
        assertEquals(-1, rules.protection(now, wearer()));
        press();
        assertEquals(100, rules.protection(now, wearer()));
        rules.shot(now, wearer(), "test");
        assertEquals(-1, rules.protection(now, wearer()));
        run(ShieldRules.DROP_TICKS);
        assertEquals(100, rules.protection(now, wearer()));
        drain(100);
        assertEquals(-1, rules.protection(now, wearer()), "waiting");
        press();
        press();
        shield = false;
        assertEquals(-1, rules.protection(now, wearer()), "removed just now");
    }

    @Test
    void aDropNeitherDrainsNorDelaysRecharge() {
        press();
        drain(50);
        run(10);
        rules.shot(now, wearer(), "test");
        run(30);
        assertEquals(60, cell.charge);
    }

    @Test
    void spectatorIsOff() {
        press();
        spectator = true;
        run(1);
        assertEquals(OFF, rules.mode());
    }
}
