package com.paulorchard.islandcraft.equipmentofarrakis.core;

import com.paulorchard.islandcraft.equipmentofarrakis.core.BeamGeometry.V3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BeamLookTest {
    @Test
    void theRampGrowsOverTwoTicksAndShrinksOverTwo() {
        BeamRamp ramp = new BeamRamp();
        assertFalse(ramp.visible());
        assertEquals(0, ramp.factor(1), 1e-9);
        ramp.tick(true, 2);
        assertEquals(0.5, ramp.factor(1), 1e-9);
        assertEquals(0.25, ramp.factor(0.5), 1e-9);
        assertTrue(ramp.visible());
        ramp.tick(true, 2);
        assertEquals(1, ramp.factor(1), 1e-9);
        ramp.tick(true, 2);
        assertEquals(1, ramp.factor(0.3), 1e-9);
        ramp.tick(false, 2);
        assertEquals(0.5, ramp.factor(1), 1e-9);
        ramp.tick(false, 2);
        assertEquals(0, ramp.factor(1), 1e-9);
        assertTrue(ramp.visible(), "the last tick still has the beam, shrinking, in its first half");
        ramp.tick(false, 2);
        assertFalse(ramp.visible());
    }

    @Test
    void aRampOfZeroTicksIsInstant() {
        BeamRamp ramp = new BeamRamp();
        ramp.tick(true, 0);
        assertEquals(1, ramp.factor(1), 1e-9);
        ramp.tick(false, 0);
        assertEquals(0, ramp.factor(1), 1e-9);
    }

    @Test
    void stoppingHalfWayShrinksFromWhereItWas() {
        BeamRamp ramp = new BeamRamp();
        ramp.tick(true, 2);
        ramp.tick(false, 2);
        assertEquals(0, ramp.factor(1), 1e-9);
        assertEquals(0.5, ramp.factor(0), 1e-9);
    }

    @Test
    void theGlowBoxIsTheCoreBoxScaledAboutItsAxis() {
        V3 from = new V3(0, 0, 0);
        V3 to = new V3(0, 0, 4);
        V3[][] core = BeamGeometry.beam(from, to, 3 / 16.0);
        V3[][] glow = BeamGeometry.beam(from, to, 9 / 16.0);
        for (int f = 0; f < core.length; f++) {
            for (int i = 0; i < 4; i++) {
                assertEquals(core[f][i].x() * 3, glow[f][i].x(), 1e-9);
                assertEquals(core[f][i].y() * 3, glow[f][i].y(), 1e-9);
                assertEquals(core[f][i].z(), glow[f][i].z(), 1e-9);
            }
        }
    }

    @Test
    void theImpactGlowIsBiggerAndHigherThanTheWhiteSquare() {
        V3 hit = new V3(1, 2, 3);
        V3 normal = new V3(0, 0, -1);
        V3[] white = BeamGeometry.impact(hit, normal, 6 / 16.0, 0.01);
        V3[] glow = BeamGeometry.impact(hit, normal, 16 / 16.0, 0.02);
        assertEquals(6 / 16.0, white[0].sub(white[1]).length(), 1e-9);
        assertEquals(1.0, glow[0].sub(glow[1]).length(), 1e-9);
        assertEquals(3 - 0.01, white[0].z(), 1e-9);
        assertEquals(3 - 0.02, glow[0].z(), 1e-9);
        for (int i = 0; i < 4; i++) {
            assertEquals(white[0].z(), white[i].z(), 1e-9, "flat on the face");
            assertEquals(glow[0].z(), glow[i].z(), 1e-9, "flat on the face");
        }
    }

    @Test
    void theDefaultsAreTheOwnersStartingNumbers() {
        CutterTuning d = CutterTuning.DEFAULTS;
        assertEquals(0.3, d.beamPixels());
        assertEquals(0.9, d.glowPixels());
        assertEquals(0xFF6A2A, d.glowColour());
        assertEquals(0.35, d.glowAlpha());
        assertEquals(2, d.rampTicks());
        assertEquals(16, d.impactGlowPixels());
        assertEquals(0.4, d.impactGlowAlpha());
        assertEquals(0, d.muzzleGlowPixels());
        assertTrue(d.palPose());
    }

    @Test
    void theFacesTurnedAwayFromTheViewerAreTheGlowsBackShell() {
        V3[][] box = BeamGeometry.beam(new V3(0, 0, 0), new V3(0, 0, 4), 9 / 16.0);
        V3[][] away = BeamGeometry.backFaces(box, new V3(10, 0, 2));
        assertTrue(away.length < box.length, "the face towards the viewer is left out");
        for (V3[] face : away) {
            double x = 0;
            for (V3 p : face) x += p.x();
            assertTrue(x / 4 <= 1e-9, "no kept face is on the viewer's side");
        }
        V3[][] fromInside = BeamGeometry.backFaces(box, new V3(0, 0, 2));
        assertEquals(box.length, fromInside.length, "from inside every face is turned away");
    }

    @Test
    void theImpactRingLeavesTheWhiteSquaresPlaceOpen() {
        V3[][] ring = BeamGeometry.ring(new V3(1, 2, 3), new V3(0, 0, -1), 1.0, 6 / 16.0, 0.02);
        assertEquals(4, ring.length);
        for (V3[] quad : ring) {
            for (V3 p : quad) {
                assertEquals(3 - 0.02, p.z(), 1e-9);
                double reach = Math.max(Math.abs(p.x() - 1), Math.abs(p.y() - 2));
                assertTrue(reach >= 3 / 16.0 - 1e-9 && reach <= 0.5 + 1e-9, "between the inner and outer squares");
            }
        }
    }

    @Test
    void aViewerOnTheBeamPullsItsFarEndBack() {
        V3 from = new V3(0, 0, 0);
        V3 to = new V3(0, 0, 5);
        V3 end = BeamGeometry.clipBeforeViewer(from, to, new V3(0.03, 0.02, 4), 0.4, 0.6);
        assertEquals(3.4, end.z(), 1e-9);
        assertEquals(to, BeamGeometry.clipBeforeViewer(from, to, new V3(2, 0, 4), 0.4, 0.6), "a viewer off to the side");
        assertEquals(to, BeamGeometry.clipBeforeViewer(from, to, new V3(0, 0, -3), 0.4, 0.6), "a viewer behind the start");
    }

    @Test
    void aShaderPackGetsATypeItHasAProgramFor() {
        assertEquals(BeamPath.Kind.DEBUG, BeamPath.choose(false));
        assertTrue(BeamPath.choose(true) != BeamPath.Kind.DEBUG, "not the debug pipeline under a shader pack");
    }

    @Test
    void aFractionOfAPixelIsAThinBox() {
        V3[][] core = BeamGeometry.beam(new V3(0, 0, 0), new V3(0, 0, 5), 0.3 / 16);
        for (V3[] face : core) {
            for (V3 p : face) assertEquals(0.15 / 16, Math.max(Math.abs(p.x()), Math.abs(p.y())), 1e-12);
        }
    }
}
