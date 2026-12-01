package com.paulorchard.islandcraft.equipmentofarrakis.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class StrengthTest {
    @Test
    void percentBecomesAFactorWithinItsRange() {
        assertEquals(1.0F, Strength.factor(100));
        assertEquals(0.25F, Strength.factor(25));
        assertEquals(1.5F, Strength.factor(150));
        assertEquals(0.25F, Strength.factor(0));
        assertEquals(0.25F, Strength.factor(-50));
        assertEquals(1.5F, Strength.factor(1000));
    }

    @Test
    void scalingMultipliesWashAndStripeButNotPaleness() {
        ShimmerLook scaled = new ShimmerLook(0.22F, 0.6F, 0.5F).scaled(0.25F);
        assertEquals(0.055F, scaled.wash(), 1.0e-6F);
        assertEquals(0.15F, scaled.band(), 1.0e-6F);
        assertEquals(0.5F, scaled.paleness());
    }

    @Test
    void scaledStrengthsStayValid() {
        ShimmerLook scaled = new ShimmerLook(0.55F, 1, 1).scaled(1.5F);
        assertEquals(0.825F, scaled.wash(), 1.0e-6F);
        assertEquals(1.0F, scaled.band());
    }

    @Test
    void nothingStaysNothingAndTheWeakestSettingStillShows() {
        assertEquals(ShimmerLook.NONE, ShimmerLook.NONE.scaled(1.5F));
        assertEquals(true, new ShimmerLook(0.22F, 0.6F, 0).scaled(Strength.factor(0)).visible());
    }
}
