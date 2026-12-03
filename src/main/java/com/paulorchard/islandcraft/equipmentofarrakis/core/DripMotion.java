package com.paulorchard.islandcraft.equipmentofarrakis.core;

/**
 * One molten drip, apart from where it is drawn: it hangs on the face, slides down it, and falls off at the lower edge
 * or at random; and it cools, faster once falling, and fades out. A molten bit of the burst starts falling. No game
 * types; the client particle moves it.
 */
public final class DripMotion {
    /** Which way is down the face. */
    public enum Face {
        /** A side face: down is world down; drips slide. */
        SIDE,
        /** A top face (firing at the floor): drips cool and fade where they are. */
        TOP,
        /** A bottom face (firing at a ceiling): drips fall at once. */
        BOTTOM;

        public static Face of(double normalY) {
            return normalY > 0.5 ? TOP : normalY < -0.5 ? BOTTOM : SIDE;
        }
    }

    public enum Phase { HANG, SLIDE, FALL }

    /** On the face, a drip cools at this times its falling rate. */
    public static final double ON_FACE_COOLING = 0.45;
    /** A sliding drip lays a trail dot this often, in seconds. */
    public static final double TRAIL_EVERY_S = 0.025;
    /** A trail dot's size, times the drip's. */
    public static final double TRAIL_SIZE = 0.6;
    /** A trail dot cools this many times as fast as a drip on the face. */
    public static final double TRAIL_COOLING = 1.4;
    /** A trail dot is gone below this temperature. */
    public static final double TRAIL_GONE_BELOW = 0.15;
    /** Gravity on a falling drip, blocks per second squared. */
    public static final double FALL_GRAVITY = 9.8;
    /** The slide speeds up with age, up to this many seconds. */
    public static final double SLIDE_AGE_CAP = 2;

    /** What one step did. */
    public record Step(double down, boolean startedFalling, int trailDots) {}

    private final Face face;
    private final double hang;
    private final double toEdge;
    private final double slideSpeed;
    private final double detachPerS;
    private final double coolPerS;
    private final boolean trail;
    private Phase phase;
    private double age;
    private double slid;
    private double temperature = 1;
    private double trailClock;

    /**
     * @param hang    seconds it sticks before sliding (already randomised)
     * @param toEdge  blocks down the face to its lower edge
     * @param falling a molten bit, flung off: falling from the start
     */
    public DripMotion(Face face, double hang, double toEdge, CutterEffects.Drips tuning, boolean falling) {
        this.face = face;
        this.hang = hang;
        this.toEdge = Math.max(0, toEdge);
        this.slideSpeed = tuning.slideSpeed();
        this.detachPerS = tuning.detachPerS();
        this.coolPerS = 1 / Math.max(0.01, tuning.coolS());
        this.trail = tuning.trail();
        this.phase = falling || face == Face.BOTTOM ? Phase.FALL : Phase.HANG;
    }

    /**
     * One step of {@code dt} seconds.
     *
     * @param detachRoll 0 to 1; below {@code detachPerS × dt} a sliding drip comes loose
     */
    public Step tick(double dt, double detachRoll) {
        age += dt;
        temperature -= coolPerS * (phase == Phase.FALL ? 1 : ON_FACE_COOLING) * dt;
        double down = 0;
        boolean fell = false;
        int dots = 0;
        if (phase == Phase.HANG && age >= hang && face == Face.SIDE) phase = Phase.SLIDE;
        if (phase == Phase.SLIDE) {
            down = slideSpeed * (1 + Math.min(age, SLIDE_AGE_CAP)) * dt;
            if (slid + down >= toEdge) {
                down = toEdge - slid;
                phase = Phase.FALL;
                fell = true;
            } else if (detachRoll < detachPerS * dt) {
                phase = Phase.FALL;
                fell = true;
            }
            slid += down;
            if (trail) {
                trailClock += dt;
                dots = (int) Math.floor(trailClock / TRAIL_EVERY_S);
                trailClock -= dots * TRAIL_EVERY_S;
            }
        }
        return new Step(down, fell, dots);
    }

    /** The block under it broke: a drip on the face falls. Whether it started falling now. */
    public boolean release() {
        if (phase == Phase.FALL) return false;
        phase = Phase.FALL;
        return true;
    }

    public Phase phase() {
        return phase;
    }

    public double temperature() {
        return temperature;
    }

    public boolean gone() {
        return MoltenColours.gone(temperature);
    }

    /** How a trail dot cools, per second: on the face, and faster than a drip. */
    public static double trailCoolPerS(CutterEffects.Drips tuning) {
        return ON_FACE_COOLING * TRAIL_COOLING / Math.max(0.01, tuning.coolS());
    }
}
