package com.paulorchard.islandcraft.equipmentofarrakis.core;

import com.paulorchard.islandcraft.equipmentofarrakis.core.BeamGeometry.V3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BeamGeometryTest {
    private static final V3 EYE = new V3(10, 5, 20);

    private static void near(V3 expected, V3 actual) {
        assertEquals(expected.x(), actual.x(), 1e-9, "x");
        assertEquals(expected.y(), actual.y(), 1e-9, "y");
        assertEquals(expected.z(), actual.z(), 1e-9, "z");
    }

    @Test
    void thirdPersonLevelFacingSouth() {
        // yaw 0 faces +z; the right hand is -x. Shoulder 0.3 below the eye.
        V3 muzzle = BeamGeometry.thirdPersonMuzzle(EYE, 0.30, 0, 0, new double[] {0.30, 0, 0.85}, false);
        near(new V3(10 - 0.30, 5 - 0.30, 20 + 0.85), muzzle);
    }

    @Test
    void thirdPersonBodyYawNinetyFacesMinusX() {
        V3 muzzle = BeamGeometry.thirdPersonMuzzle(EYE, 0.30, 90, 0, new double[] {0.30, 0, 0.85}, false);
        // forward is -x, the right hand is -z
        near(new V3(10 - 0.85, 5 - 0.30, 20 - 0.30), muzzle);
    }

    @Test
    void lookingDownThirtyDegreesLowersTheForwardPart() {
        V3 muzzle = BeamGeometry.thirdPersonMuzzle(EYE, 0.30, 0, 30, new double[] {0.30, 0, 0.85}, false);
        assertEquals(5 - 0.30 - 0.85 * Math.sin(Math.toRadians(30)), muzzle.y(), 1e-9);
        assertEquals(20 + 0.85 * Math.cos(Math.toRadians(30)), muzzle.z(), 1e-9);
        assertEquals(10 - 0.30, muzzle.x(), 1e-9);
    }

    @Test
    void aLeftHandMirrorsTheSide() {
        V3 muzzle = BeamGeometry.thirdPersonMuzzle(EYE, 0.30, 0, 0, new double[] {0.30, 0, 0.85}, true);
        assertEquals(10 + 0.30, muzzle.x(), 1e-9);
    }

    @Test
    void firstPersonUsesTheCameraFrame() {
        V3 forward = new V3(0, 0, 1);
        V3 up = new V3(0, 1, 0);
        V3 right = new V3(-1, 0, 0);
        V3 muzzle = BeamGeometry.firstPersonMuzzle(EYE, forward, up, right, new double[] {0.20, 0.22, 0.55});
        near(new V3(10 - 0.20, 5 - 0.22, 20 + 0.55), muzzle);
    }

    @Test
    void noHitEndsFiveBlocksAlongTheLook() {
        V3 end = BeamGeometry.hitEnd(EYE, new V3(0, 0, 2), CutterRay.RANGE, null);
        near(new V3(10, 5, 25), end);
        V3 hit = new V3(1, 2, 3);
        near(hit, BeamGeometry.hitEnd(EYE, new V3(0, 0, 1), CutterRay.RANGE, hit));
    }

    @Test
    void theBeamBoxHasTheLengthAndThickness() {
        V3[][] faces = BeamGeometry.beam(new V3(0, 0, 0), new V3(0, 0, 4), 3 / 16.0);
        assertEquals(6, faces.length);
        double minZ = 99;
        double maxZ = -99;
        for (V3[] face : faces) {
            assertEquals(4, face.length);
            for (V3 p : face) {
                minZ = Math.min(minZ, p.z());
                maxZ = Math.max(maxZ, p.z());
                assertEquals(3 / 32.0, Math.max(Math.abs(p.x()), Math.abs(p.y())), 1e-9);
            }
        }
        assertEquals(0, minZ, 1e-9);
        assertEquals(4, maxZ, 1e-9);
    }

    @Test
    void theImpactSquareLiesOnTheFaceLifted() {
        V3[] square = BeamGeometry.impact(new V3(1, 2, 3), new V3(0, 1, 0), 6 / 16.0, 0.01);
        assertEquals(4, square.length);
        for (V3 p : square) {
            assertEquals(2.01, p.y(), 1e-9);
            assertEquals(3 / 16.0, Math.max(Math.abs(p.x() - 1), Math.abs(p.z() - 3)), 1e-9);
        }
        double side = square[0].sub(square[1]).length();
        assertEquals(6 / 16.0, side, 1e-9);
        assertTrue(square[0].sub(square[2]).length() > side);
    }
}
