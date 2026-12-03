package com.paulorchard.islandcraft.equipmentofarrakis.core;

import com.paulorchard.islandcraft.equipmentofarrakis.core.BeamGeometry.V3;

/**
 * Where sparks and molten bits fly, from the random numbers given (each 0 to 1), so that the rules are testable. No game
 * types. Velocities in blocks per second.
 */
public final class EffectMotion {
    /** The burst's sparks: a wider cone, and faster. */
    public static final double BURST_CONE_DEG = 85;
    public static final double BURST_SPEED = 1.2;
    /** Sparks get an upward push of this times their speed. */
    public static final double SPARK_LIFT = 0.15;
    /** Air drag on sparks: the speed kept after one second. */
    public static final double SPARK_DRAG_PER_S = 0.8;
    /** On the bounce, the sideways speed kept. */
    public static final double BOUNCE_SIDEWAYS = 0.6;
    /** A falling drip drifts out from the face at this speed, from the first to the second. */
    public static final double DRIFT_MIN = 0.08;
    public static final double DRIFT_MAX = 0.3;
    /** How far from the hit point drips appear, in blocks (1.5 px). */
    public static final double DRIP_SCATTER = 1.5 / 16;

    private EffectMotion() {}

    /**
     * A unit direction, uniform over the solid angle within {@code halfAngleDeg} of {@code axis}.
     *
     * @param u how far out from the axis (0 on it, 1 at the cone's edge)
     * @param v where round the axis
     */
    public static V3 inCone(V3 axis, double halfAngleDeg, double u, double v) {
        V3 n = axis.unit();
        double cosMax = Math.cos(Math.toRadians(halfAngleDeg));
        double cos = 1 - u * (1 - cosMax);
        double sin = Math.sqrt(Math.max(0, 1 - cos * cos));
        double phi = 2 * Math.PI * v;
        V3[] t = tangents(n);
        return n.mul(cos).add(t[0].mul(sin * Math.cos(phi))).add(t[1].mul(sin * Math.sin(phi))).unit();
    }

    /** A spark's starting velocity: in the cone round the normal, at its speed, with the upward push. */
    public static V3 spark(V3 normal, double coneDeg, double speed, double spread, double u, double v, double s) {
        double fast = speed * (1 + spread * (2 * s - 1));
        return inCone(normal, coneDeg, u, v).mul(fast).add(new V3(0, SPARK_LIFT * speed, 0));
    }

    /**
     * A molten bit of the burst: any direction across the face at 0.5 to 2, plus 0.8 up and 0.5 to 1.8 out.
     *
     * @param a where round, across the face
     * @param b how fast across
     * @param c how fast out
     */
    public static V3 moltenBit(V3 normal, double a, double b, double c) {
        V3[] t = tangents(normal.unit());
        double phi = 2 * Math.PI * a;
        V3 across = t[0].mul(Math.cos(phi)).add(t[1].mul(Math.sin(phi))).mul(0.5 + 1.5 * b);
        return across.add(new V3(0, 0.8, 0)).add(normal.unit().mul(0.5 + 1.3 * c));
    }

    /** A point within {@link #DRIP_SCATTER} of the hit point, on the face. */
    public static V3 onFace(V3 hit, V3 normal, double a, double b) {
        V3[] t = tangents(normal.unit());
        return hit.add(t[0].mul((2 * a - 1) * DRIP_SCATTER)).add(t[1].mul((2 * b - 1) * DRIP_SCATTER));
    }

    /** The speed a falling drip drifts out from its face. */
    public static double drift(double a) {
        return DRIFT_MIN + (DRIFT_MAX - DRIFT_MIN) * a;
    }

    /** The speed kept after {@code dt} seconds of drag. */
    public static double drag(double dt) {
        return Math.pow(SPARK_DRAG_PER_S, dt);
    }

    /** The velocity after one bounce off the ground: up again, slowed; sideways slowed. */
    public static V3 bounce(V3 velocity, double bounce) {
        return new V3(velocity.x() * BOUNCE_SIDEWAYS, Math.abs(velocity.y()) * bounce, velocity.z() * BOUNCE_SIDEWAYS);
    }

    /** Two unit vectors across a face with this unit normal, at right angles to it and each other. */
    public static V3[] tangents(V3 n) {
        V3 reference = Math.abs(n.y()) > 0.99 ? new V3(1, 0, 0) : new V3(0, 1, 0);
        V3 u = n.cross(reference).unit();
        return new V3[] {u, n.cross(u).unit()};
    }
}
