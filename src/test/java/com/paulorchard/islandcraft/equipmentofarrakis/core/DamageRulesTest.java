package com.paulorchard.islandcraft.equipmentofarrakis.core;

import static com.paulorchard.islandcraft.equipmentofarrakis.core.DamageRules.Kind.BREAKING;
import static com.paulorchard.islandcraft.equipmentofarrakis.core.DamageRules.Kind.COVERED;
import static com.paulorchard.islandcraft.equipmentofarrakis.core.DamageRules.Kind.IGNORED;
import static com.paulorchard.islandcraft.equipmentofarrakis.core.DamageRules.Kind.PASSES;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class DamageRulesTest {
    private static DamageRules.Verdict hit(float damage, int charge) {
        return DamageRules.judge(new DamageRules.Hit(damage, true, false, false, charge, 0, 0, false));
    }

    private static DamageRules.Verdict inWindow(float damage, int charge, float lastHurt, boolean bypasses) {
        return DamageRules.judge(new DamageRules.Hit(damage, true, false, false, charge, 18, lastHurt, bypasses));
    }

    @Test
    void aCoveredHitCostsItsFullStrengthRoundedUp() {
        assertEquals(new DamageRules.Verdict(COVERED, 8, 8, 0), hit(8, 100));
        assertEquals(8, hit(7.2F, 100).drain());
        assertEquals(1, hit(0.1F, 100).drain());
        assertEquals(7, hit(7.000001F, 100).drain(), "float noise costs nothing");
    }

    @Test
    void aHitOfExactlyTheChargeIsStillCovered() {
        assertEquals(COVERED, hit(30, 30).kind());
        assertEquals(30, hit(30, 30).drain());
    }

    @Test
    void theBreakingHitTakesWhatIsLeftAndHandsOnTheRest() {
        assertEquals(new DamageRules.Verdict(BREAKING, 5, 7, 7), hit(12, 5));
        assertEquals(new DamageRules.Verdict(BREAKING, 5, 0.5F, 0.5F), hit(5.5F, 5));
    }

    @Test
    void onlyStoppedTypesAreTheShieldsBusinessAndSlowWins() {
        assertEquals(PASSES, DamageRules.judge(new DamageRules.Hit(8, false, false, false, 100, 0, 0, false)).kind());
        assertEquals(PASSES, DamageRules.judge(new DamageRules.Hit(8, true, true, false, 100, 0, 0, false)).kind());
        assertEquals(PASSES, DamageRules.judge(new DamageRules.Hit(8, true, false, true, 100, 0, 0, false)).kind());
    }

    @Test
    void noProtectionWithoutARaisedShieldAndNothingForNoDamage() {
        assertEquals(new DamageRules.Verdict(PASSES, 0, 8, 8), hit(8, -1));
        assertEquals(PASSES, hit(0, 100).kind());
        assertEquals(PASSES, hit(-3, 100).kind());
    }

    @Test
    void aHitVanillaWouldIgnoreCostsNothing() {
        assertEquals(IGNORED, inWindow(8, 100, 8, false).kind());
        assertEquals(IGNORED, inWindow(5, 100, 8, false).kind());
        assertEquals(0, inWindow(5, 100, 8, false).drain());
    }

    @Test
    void aStrongerHitInTheWindowCostsOnlyTheDifference() {
        assertEquals(new DamageRules.Verdict(COVERED, 4, 12, 0), inWindow(12, 100, 8, false));
        // The shield takes 3 of the extra 10; vanilla will take the earlier 8 off what it is handed.
        assertEquals(new DamageRules.Verdict(BREAKING, 3, 15, 7), inWindow(18, 3, 8, false));
    }

    @Test
    void theWindowEndsAndSomeTypesIgnoreIt() {
        assertEquals(8, DamageRules.judge(new DamageRules.Hit(8, true, false, false, 100, 10, 8, false)).drain());
        assertEquals(8, inWindow(8, 100, 8, true).drain());
    }

    @Test
    void aCoveredHitIsCancelledUnlessABlockHasSomethingToDo() {
        assertEquals(DamageRules.Route.CANCEL, DamageRules.route(COVERED, false));
        assertEquals(DamageRules.Route.AT_BLOCK, DamageRules.route(COVERED, true));
        assertEquals(DamageRules.Route.REDUCE, DamageRules.route(BREAKING, false));
        assertEquals(DamageRules.Route.REDUCE, DamageRules.route(BREAKING, true));
        assertEquals(DamageRules.Route.LEAVE, DamageRules.route(PASSES, true));
        assertEquals(DamageRules.Route.LEAVE, DamageRules.route(IGNORED, false));
    }

    @Test
    void pushesStopWithCoveredAndIgnoredHitsOnly() {
        assertTrue(DamageRules.stopsPush(COVERED));
        assertTrue(DamageRules.stopsPush(IGNORED));
        assertFalse(DamageRules.stopsPush(BREAKING));
        assertFalse(DamageRules.stopsPush(PASSES));
    }
}
