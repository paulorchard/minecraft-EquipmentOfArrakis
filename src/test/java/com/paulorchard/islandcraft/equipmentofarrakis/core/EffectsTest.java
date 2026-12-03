package com.paulorchard.islandcraft.equipmentofarrakis.core;

import com.paulorchard.islandcraft.equipmentofarrakis.core.BeamGeometry.V3;
import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EffectsTest {
    private static final CutterEffects D = CutterEffects.DEFAULTS;

    @Test
    void sparkColoursRunFromWhiteToDarkRedOverLife() {
        int[] c = D.sparks().colours();
        assertEquals(0xFFFFFF, MoltenColours.overLife(c, 0));
        assertEquals(0xFFC040, MoltenColours.overLife(c, 0.5));
        assertEquals(0xC03010, MoltenColours.overLife(c, 1));
        assertEquals(MoltenColours.mix(0xFFFFFF, 0xFFF0A0, 0.4), MoltenColours.overLife(c, 0.1));
    }

    @Test
    void sparksAreOpaqueUntilTheLastFifteenPercent() {
        assertEquals(1, MoltenColours.sparkAlpha(0));
        assertEquals(1, MoltenColours.sparkAlpha(0.85));
        assertEquals(0.5, MoltenColours.sparkAlpha(0.925), 1e-9);
        assertEquals(0, MoltenColours.sparkAlpha(1));
    }

    @Test
    void dripColoursFollowTemperatureStops() {
        int[] c = D.drips().colours();
        assertEquals(0xFFE080, MoltenColours.overTemperature(c, MoltenColours.STOPS, 1));
        assertEquals(0xFFA030, MoltenColours.overTemperature(c, MoltenColours.STOPS, 0.8));
        assertEquals(0xB01E0C, MoltenColours.overTemperature(c, MoltenColours.STOPS, 0.38));
        assertEquals(0x3A3A3A, MoltenColours.overTemperature(c, MoltenColours.STOPS, 0));
        assertEquals(0x3A3A3A, MoltenColours.overTemperature(c, MoltenColours.STOPS, -0.05));
        assertEquals(MoltenColours.mix(0xFF5018, 0xB01E0C, 0.5),
                MoltenColours.overTemperature(c, MoltenColours.STOPS, 0.49));
    }

    @Test
    void dripsFadeBelowZeroAndAreGoneAtMinusFade() {
        assertEquals(1, MoltenColours.dripAlpha(0.3));
        assertEquals(1, MoltenColours.dripAlpha(0));
        assertEquals(0.5, MoltenColours.dripAlpha(-0.06), 1e-9);
        assertFalse(MoltenColours.gone(-0.1));
        assertTrue(MoltenColours.gone(-0.12));
    }

    @Test
    void everySparkDirectionIsInsideTheCone() {
        Random random = new Random(7);
        V3[] normals = {new V3(1, 0, 0), new V3(0, 1, 0), new V3(0, -1, 0), new V3(0, 0, -1)};
        for (V3 n : normals) {
            for (int i = 0; i < 2000; i++) {
                V3 d = EffectMotion.inCone(n, 42, random.nextDouble(), random.nextDouble());
                assertEquals(1, d.length(), 1e-9);
                assertTrue(Math.toDegrees(Math.acos(Math.min(1, d.dot(n)))) <= 42 + 1e-6);
            }
        }
        V3 edge = EffectMotion.inCone(new V3(0, 0, 1), 42, 1, 0.3);
        assertEquals(42, Math.toDegrees(Math.acos(edge.z())), 1e-6);
    }

    @Test
    void sparkSpeedIsInItsSpreadPlusTheUpwardPush() {
        V3 n = new V3(1, 0, 0);
        V3 slow = EffectMotion.spark(n, 0, 3.5, 0.5, 0, 0, 0);
        assertEquals(1.75, slow.x(), 1e-9);
        assertEquals(0.15 * 3.5, slow.y(), 1e-9);
        assertEquals(5.25, EffectMotion.spark(n, 0, 3.5, 0.5, 0, 0, 1).x(), 1e-9);
    }

    @Test
    void theBounceTurnsUpAndSlows() {
        V3 b = EffectMotion.bounce(new V3(1, -2, 0.5), 0.35);
        assertEquals(0.6, b.x(), 1e-9);
        assertEquals(0.7, b.y(), 1e-9);
        assertEquals(0.3, b.z(), 1e-9);
    }

    @Test
    void moltenBitsGoOutAndUp() {
        Random random = new Random(3);
        V3 n = new V3(0, 0, -1);
        for (int i = 0; i < 500; i++) {
            V3 v = EffectMotion.moltenBit(n, random.nextDouble(), random.nextDouble(), random.nextDouble());
            double out = v.dot(n);
            assertTrue(out >= 0.5 - 1e-9 && out <= 1.8 + 1e-9, "out " + out);
        }
    }

    @Test
    void dripsStayWithinOneAndAHalfPixelsOnTheFace() {
        V3 hit = new V3(2, 3, 4);
        V3 n = new V3(-1, 0, 0);
        V3 p = EffectMotion.onFace(hit, n, 1, 0);
        assertEquals(0, p.sub(hit).dot(n), 1e-12);
        assertEquals(1.5 / 16, Math.abs(p.y() - 3), 1e-12);
        assertEquals(1.5 / 16, Math.abs(p.z() - 4), 1e-12);
    }

    @Test
    void theFaceRuleByNormal() {
        assertEquals(DripMotion.Face.SIDE, DripMotion.Face.of(0));
        assertEquals(DripMotion.Face.TOP, DripMotion.Face.of(1));
        assertEquals(DripMotion.Face.BOTTOM, DripMotion.Face.of(-1));
    }

    @Test
    void aSideDripHangsThenSlidesThenFallsAtTheLowerEdge() {
        DripMotion drip = new DripMotion(DripMotion.Face.SIDE, 0.35, 0.2, D.drips(), false);
        double t = 0;
        while (t < 0.3) {
            assertEquals(0, drip.tick(0.05, 1).down());
            assertEquals(DripMotion.Phase.HANG, drip.phase());
            t += 0.05;
        }
        double slid = 0;
        boolean fell = false;
        for (int i = 0; i < 200 && !fell; i++) {
            DripMotion.Step step = drip.tick(0.05, 1);
            slid += step.down();
            fell = step.startedFalling();
        }
        assertTrue(fell);
        assertEquals(DripMotion.Phase.FALL, drip.phase());
        assertEquals(0.2, slid, 1e-9);
    }

    @Test
    void aSlidingDripCanComeLoose() {
        DripMotion drip = new DripMotion(DripMotion.Face.SIDE, 0, 5, D.drips(), false);
        drip.tick(0.05, 1);
        assertEquals(DripMotion.Phase.SLIDE, drip.phase());
        assertTrue(drip.tick(0.05, 0).startedFalling());
    }

    @Test
    void aSlidingDripLaysTwoTrailDotsATick() {
        DripMotion drip = new DripMotion(DripMotion.Face.SIDE, 0, 5, D.drips(), false);
        drip.tick(0.05, 1);
        int dots = 0;
        for (int i = 0; i < 10; i++) dots += drip.tick(0.05, 1).trailDots();
        assertTrue(dots >= 19 && dots <= 21, "dots " + dots);
    }

    @Test
    void onTheFloorDripsNeverSlideAndOnACeilingTheyFallAtOnce() {
        DripMotion floor = new DripMotion(DripMotion.Face.TOP, 0.1, 1, D.drips(), false);
        for (int i = 0; i < 100; i++) assertEquals(0, floor.tick(0.05, 0).down());
        assertEquals(DripMotion.Phase.HANG, floor.phase());
        assertTrue(floor.gone(), "cools and fades where it is");
        DripMotion ceiling = new DripMotion(DripMotion.Face.BOTTOM, 0.35, 1, D.drips(), false);
        assertEquals(DripMotion.Phase.FALL, ceiling.phase());
    }

    @Test
    void fallingCoolsFasterThanOnTheFace() {
        DripMotion falling = new DripMotion(DripMotion.Face.SIDE, 1, 1, D.drips(), true);
        DripMotion hanging = new DripMotion(DripMotion.Face.SIDE, 10, 1, D.drips(), false);
        falling.tick(0.5, 1);
        hanging.tick(0.5, 1);
        assertEquals(1 - 0.5 / 1.1, falling.temperature(), 1e-9);
        assertEquals(1 - 0.45 * 0.5 / 1.1, hanging.temperature(), 1e-9);
        assertTrue(hanging.release());
        assertFalse(hanging.release());
    }

    @Test
    void theSpawnCounterKeepsTheFraction() {
        SpawnCounter counter = new SpawnCounter();
        int total = 0;
        for (int i = 0; i < 20; i++) total += counter.take(9, 0.05);
        assertEquals(9, total);
        SpawnCounter third = new SpawnCounter();
        assertEquals(0, third.take(1, 0.4));
        assertEquals(0, third.take(1, 0.4));
        assertEquals(1, third.take(1, 0.4));
    }

    @Test
    void theHeatGlowGrowsAndReddens() {
        CutterEffects.HeatGlow g = D.heatGlow();
        assertEquals(10, MoltenColours.glowWidth(g, 0));
        assertEquals(18, MoltenColours.glowWidth(g, 0.5));
        assertEquals(26, MoltenColours.glowWidth(g, 1));
        assertEquals(0xFF6A2A, MoltenColours.glowColour(g, 0));
        assertEquals(0xFF2A10, MoltenColours.glowColour(g, 1));
    }
}
