package com.paulorchard.islandcraft.equipmentofarrakis.core;

/**
 * How the held-item shimmer looks at one moment. Holds no game types.
 *
 * @param wash     strength of the even colour over the whole item, 0 to 1
 * @param band     strength of the stripe that sweeps along it, 0 to 1
 * @param paleness how far the wash is shifted from the base colour to the flash colour, 0 to 1
 */
public record ShimmerLook(float wash, float band, float paleness) {
    public static final ShimmerLook NONE = new ShimmerLook(0, 0, 0);

    /** Length of one on or off step of the flicker while breaking. */
    static final long FLICKER_MILLIS = 50;
    static final float FLICKER_LOW = 0.35F;

    /**
     * @param washOpacity  wash at the top of the breathing pulse
     * @param bandOpacity  stripe at the top of the breathing pulse
     * @param flashOpacity wash at the height of a hit or break flash
     */
    public record Settings(float washOpacity, float bandOpacity, float flashOpacity, float breatheSeconds,
            float breatheDepth, long breakMillis, long breakFlashMillis) {}

    public boolean visible() {
        return wash > 0 || band > 0;
    }

    /** This look with the player's strength setting applied to wash and stripe; both stay within 0 to 1. */
    public ShimmerLook scaled(float factor) {
        return new ShimmerLook(Strength.clamp(wash * factor), Strength.clamp(band * factor), paleness);
    }

    /** The look for a shield phase; {@code elapsed} and {@code progress} are {@link ShieldState}'s. */
    public static ShimmerLook of(ShieldState.Phase phase, long elapsed, float progress, Settings settings) {
        return switch (phase) {
            case OFF, DROPPED -> NONE;
            case UP -> {
                // The same pulse, in step, as the hotbar glow.
                float breath = GlowMotion.breathe(elapsed / 1000.0F, settings.breatheSeconds(), settings.breatheDepth());
                yield new ShimmerLook(settings.washOpacity() * breath, settings.bandOpacity() * breath, 0);
            }
            case HIT -> {
                float flash = GlowMotion.flash(progress);
                yield new ShimmerLook(mix(settings.washOpacity(), settings.flashOpacity(), flash),
                        mix(settings.bandOpacity(), 1, flash), flash);
            }
            case BREAKING -> breaking(elapsed, settings);
        };
    }

    /** A full flash, then a flickering fade to nothing. */
    private static ShimmerLook breaking(long elapsed, Settings settings) {
        long flash = Math.min(settings.breakFlashMillis(), settings.breakMillis());
        if (elapsed < flash) return new ShimmerLook(settings.flashOpacity(), 1, 1);
        float done = Math.min(1, (elapsed - flash) / (float) Math.max(1, settings.breakMillis() - flash));
        float flicker = ((elapsed - flash) / FLICKER_MILLIS) % 2 == 0 ? FLICKER_LOW : 1;
        float strength = (1 - done) * flicker;
        return new ShimmerLook(settings.flashOpacity() * strength, strength, 1 - done);
    }

    private static float mix(float from, float to, float amount) {
        return from + (to - from) * amount;
    }

    /**
     * The stripe texture's horizontal coordinate for a point of the item, in item units (an item is about one
     * across). It rises along the item's diagonal, so the stripe is slanted, and falls with time, so the stripe
     * travels up the item.
     *
     * @param phase   how far through one sweep, 0 to 1
     * @param spacing distance between one stripe and the next
     */
    public static float sweep(float x, float y, float z, float phase, float spacing) {
        return (x + y + 0.5F * z) / spacing - phase;
    }

    /** How far through the current sweep a clock in milliseconds is. */
    public static float sweepPhase(long now, long periodMillis) {
        long period = Math.max(1, periodMillis);
        return Math.floorMod(now, period) / (float) period;
    }
}
