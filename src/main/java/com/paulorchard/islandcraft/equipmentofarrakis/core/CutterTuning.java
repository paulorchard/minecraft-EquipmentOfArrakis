package com.paulorchard.islandcraft.equipmentofarrakis.core;

/**
 * Every number of the Cutter Ray's look and sound that the owner tunes without a rebuild (the file
 * {@code cutter_ray/tuning.json}). These are the compiled defaults, used when the file is missing or broken.
 * Blocks unless said otherwise; colours are 0xRRGGBB; no game types. The effects where the beam meets a block are
 * {@link CutterEffects}, in the same file.
 *
 * @param palPose            the Player Animation Library pose is on (the base since 0.13.0); off is the game's crossbow pose
 * @param handTranslation    first-person hand with the PAL pose off: x (mirrored for a left hand), y, z
 * @param handRotation       degrees about x, y and z (y and z mirrored for a left hand)
 * @param handScale          scale
 * @param beamPixels         the white core's thickness, in pixels (sixteenths of a block)
 * @param coreColour         the core's colour
 * @param glowPixels         the coloured glow box's thickness, in pixels
 * @param glowColour         the beam glow's colour (and the muzzle glow's)
 * @param glowAlpha          the beam glow's opacity, 0 to 1
 * @param rampTicks          ticks for the beam to grow in and shrink out; 0 is instant
 * @param muzzleGlowPixels   side of the small glow cube at the muzzle, in pixels; 0 is off
 * @param sounds             the firing sound's layers
 */
public record CutterTuning(boolean palPose, double[] handTranslation, double[] handRotation, double[] handScale,
        double beamPixels, int coreColour, double glowPixels, int glowColour, double glowAlpha, double rampTicks,
        double muzzleGlowPixels, CutterSounds sounds) {
    /** The defaults. The hand numbers are the vanilla charged crossbow's, and only matter with the PAL pose off. */
    public static final CutterTuning DEFAULTS = new CutterTuning(true,
            new double[] {-0.081864, -0.52, -0.72}, new double[] {0, 10, 0}, new double[] {1, 1, 1},
            0.3, CutterRay.BEAM_COLOUR, 0.9, 0xFF6A2A, 0.35, 2, 0, CutterSounds.DEFAULTS);
}
