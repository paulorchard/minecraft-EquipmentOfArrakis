package com.paulorchard.islandcraft.equipmentofarrakis.core;

/** How the glow's brightness and fragments change over time. */
public final class GlowMotion {
    private static final double GRAVITY = 320;

    private GlowMotion() {}

    /** The steady glow's share of its opacity: starts at 1, dips by {@code depth} half way through a cycle. */
    public static float breathe(float seconds, float period, float depth) {
        if (period <= 0) return 1;
        return (float) (1 - depth * (0.5 - 0.5 * Math.cos(2 * Math.PI * seconds / period)));
    }

    /** How much of a hit's flash is left: all of it at first, none at the end. */
    public static float flash(float progress) {
        return Math.max(0, 1 - progress * progress);
    }

    /**
     * Where a fragment is {@code seconds} after it broke off: GUI pixels right and down. It is thrown up and
     * away from the centre, then falls. The spread is fixed by the fragment's place, not random.
     */
    public static float[] offset(int column, int row, float seconds) {
        int hash = (column * 73856093) ^ (row * 19349663);
        float spreadX = ((hash >>> 3) & 31) / 31.0F;
        float spreadY = ((hash >>> 9) & 31) / 31.0F;
        double vx = (column < 0 ? -1 : 1) * (8 + 40 * spreadX);
        double vy = -(15 + 55 * spreadY);
        return new float[] {(float) (vx * seconds), (float) (vy * seconds + 0.5 * GRAVITY * seconds * seconds)};
    }
}
