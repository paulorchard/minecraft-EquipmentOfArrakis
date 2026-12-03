package com.paulorchard.islandcraft.equipmentofarrakis.core;

/** The colour and fade rules of the sparks, the drips and the heat glow. No game types. */
public final class MoltenColours {
    /** The temperatures of a drip's six colours, hottest first. */
    public static final double[] STOPS = {1, 0.8, 0.6, 0.38, 0.2, 0};
    /** Below temperature 0 a drip fades out over this much more cooling. */
    public static final double FADE = 0.12;
    /** A spark is opaque until this much of its life is gone, then fades to nothing. */
    public static final double SPARK_FADE_FROM = 0.85;
    /** Drips hotter than this have a soft glow round them. */
    public static final double HALO_ABOVE = 0.35;

    private MoltenColours() {}

    /** A spark's colour at {@code life} (0 born, 1 dead): the colours evenly spaced over its life. */
    public static int overLife(int[] colours, double life) {
        if (colours.length == 1) return colours[0];
        double t = clamp(life) * (colours.length - 1);
        int i = Math.min(colours.length - 2, (int) Math.floor(t));
        return mix(colours[i], colours[i + 1], t - i);
    }

    /** A spark's opacity at {@code life}. */
    public static double sparkAlpha(double life) {
        if (life <= SPARK_FADE_FROM) return 1;
        return clamp((1 - life) / (1 - SPARK_FADE_FROM));
    }

    /**
     * A drip's colour at {@code temperature} (1 hottest, 0 cold), at the temperatures in {@code stops} (falling, one
     * per colour). Hotter than the first stop is the first colour; colder than the last is the last.
     */
    public static int overTemperature(int[] colours, double[] stops, double temperature) {
        int n = Math.min(colours.length, stops.length);
        if (temperature >= stops[0]) return colours[0];
        for (int i = 1; i < n; i++) {
            if (temperature >= stops[i]) {
                double f = (stops[i - 1] - temperature) / (stops[i - 1] - stops[i]);
                return mix(colours[i - 1], colours[i], f);
            }
        }
        return colours[n - 1];
    }

    /** A drip's opacity: 1 down to temperature 0, then to nothing over {@link #FADE}. */
    public static double dripAlpha(double temperature) {
        if (temperature >= 0) return 1;
        return clamp(1 + temperature / FADE);
    }

    /** A drip has faded out. */
    public static boolean gone(double temperature) {
        return temperature <= -FADE;
    }

    /** The heat glow's width in px at break progress 0 to 1. */
    public static double glowWidth(CutterEffects.HeatGlow glow, double progress) {
        return glow.startPx() + (glow.atBreakPx() - glow.startPx()) * clamp(progress);
    }

    /** The heat glow's colour at break progress 0 to 1: from the first colour to the second. */
    public static int glowColour(CutterEffects.HeatGlow glow, double progress) {
        int[] c = glow.colours();
        return c.length < 2 ? c[0] : mix(c[0], c[1], clamp(progress));
    }

    /** 0xRRGGBB between {@code a} and {@code b}. */
    public static int mix(int a, int b, double f) {
        f = clamp(f);
        int r = (int) Math.round(((a >> 16) & 255) * (1 - f) + ((b >> 16) & 255) * f);
        int g = (int) Math.round(((a >> 8) & 255) * (1 - f) + ((b >> 8) & 255) * f);
        int bl = (int) Math.round((a & 255) * (1 - f) + (b & 255) * f);
        return (r << 16) | (g << 8) | bl;
    }

    private static double clamp(double v) {
        return Math.max(0, Math.min(1, v));
    }
}
