package com.paulorchard.islandcraft.equipmentofarrakis.core;

/**
 * The numbers of what happens where the beam meets a block: sparks, molten drips, the burst when the block breaks and
 * the heat glow on the face. The {@code effects} object of {@code cutter_ray/tuning.json}; these are the compiled
 * defaults, the owner's previs numbers. Units: px is 1/16 block, seconds, blocks per second; colours 0xRRGGBB.
 */
public record CutterEffects(Sparks sparks, Drips drips, Burst burst, HeatGlow heatGlow) {
    /**
     * @param perTick     sparks thrown each tick while the beam hits a block
     * @param speed       blocks per second
     * @param speedSpread the speed is {@code speed × (1 ± speedSpread)}
     * @param lifeS       seconds, times 0.7 to 1.3
     * @param coneDeg     half-angle of the cone round the face's outward normal
     * @param gravity     blocks per second squared
     * @param streakS     the streak is as long as this many seconds of travel
     * @param widthPx     the streak's width
     * @param bounce      the vertical speed kept on the one bounce off the ground
     * @param colours     over the spark's life, evenly spaced, birth to death
     */
    public record Sparks(double perTick, double speed, double speedSpread, double lifeS, double coneDeg,
            double gravity, double streakS, double widthPx, double bounce, int[] colours) {}

    /**
     * @param perSecond  drips per second (the fraction is kept across ticks)
     * @param hangS      seconds a drip sticks before it slides, times 0.6 to 1.4
     * @param slideSpeed blocks per second down the face, times {@code 1 + min(age, 2)}
     * @param detachPerS chance per second that a sliding drip comes loose
     * @param coolS      seconds from full heat to cold while falling (0.45 times as fast on the face)
     * @param sizePx     the drip's size, times 0.7 to 1.3
     * @param trail      a sliding drip leaves a short glowing trail
     * @param colours    over temperature 1 to 0, at {@link MoltenColours#STOPS}
     */
    public record Drips(double perSecond, double hangS, double slideSpeed, double detachPerS, double coolS,
            double sizePx, boolean trail, int[] colours) {}

    /** When the block breaks: sparks in a wide cone and molten bits flung out. */
    public record Burst(int sparks, int moltenBits) {}

    /**
     * The glow on the face that is hit, which grows and reddens as the block nears breaking.
     *
     * @param startPx   its width with nothing broken yet
     * @param atBreakPx its width just before the block breaks
     * @param colours   the colour at the start, the colour at the break, and the hot centre's colour
     */
    public record HeatGlow(double startPx, double atBreakPx, int[] colours) {}

    public static final CutterEffects DEFAULTS = new CutterEffects(
            new Sparks(3, 3.5, 0.5, 0.2, 42, 12, 0.035, 0.5, 0.35,
                    new int[] {0xFFFFFF, 0xFFF0A0, 0xFFC040, 0xFF7020, 0xC03010}),
            new Drips(9, 0.35, 0.5, 0.3, 1.1, 1.2, true,
                    new int[] {0xFFE080, 0xFFA030, 0xFF5018, 0xB01E0C, 0x4A2A24, 0x3A3A3A}),
            new Burst(22, 10),
            new HeatGlow(10, 26, new int[] {0xFF6A2A, 0xFF2A10, 0xFFF0C0}));
}
