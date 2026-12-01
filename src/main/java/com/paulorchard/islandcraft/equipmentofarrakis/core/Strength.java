package com.paulorchard.islandcraft.equipmentofarrakis.core;

/**
 * The player's "Shield effect strength" setting, in percent. Its lowest value is not zero on purpose: the shield has to
 * stay visible. Holds no game types.
 */
public final class Strength {
    public static final int MIN = 25;
    public static final int MAX = 150;
    public static final int DEFAULT = 100;

    private Strength() {}

    /** What to multiply the shimmer's strengths by. Percentages outside the range are brought into it. */
    public static float factor(int percent) {
        return Math.max(MIN, Math.min(MAX, percent)) / 100.0F;
    }

    /** An opacity, kept within 0 to 1. */
    static float clamp(float opacity) {
        return Math.max(0, Math.min(1, opacity));
    }
}
