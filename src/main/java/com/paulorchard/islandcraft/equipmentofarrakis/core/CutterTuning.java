package com.paulorchard.islandcraft.equipmentofarrakis.core;

/**
 * Every number of the Cutter Ray's look that the owner tunes without a rebuild (the file
 * {@code cutter_ray/tuning.json}). These are the compiled defaults, used when the file is missing or broken.
 * Blocks unless said otherwise; colours are 0xRRGGBB; no game types.
 *
 * @param palPose            the Player Animation Library pose is on (the crossbow pose is the base, so default off)
 * @param handTranslation    first-person hand: x (mirrored for a left hand), y, z
 * @param handRotation       degrees about x, y and z (y and z mirrored for a left hand)
 * @param handScale          scale
 * @param firstMuzzle        first-person muzzle from the camera: right, down, forward
 * @param thirdMuzzle        third-person muzzle in the body frame from the shoulder: right, up, forward
 * @param shoulderDrop       the shoulder is this far below the eye
 * @param beamPixels         the white core's thickness, in pixels (sixteenths of a block)
 * @param coreColour         the core's colour
 * @param glowPixels         the coloured glow box's thickness, in pixels
 * @param glowColour         the glow's colour (beam, impact and muzzle glow)
 * @param glowAlpha          the beam glow's opacity, 0 to 1
 * @param rampTicks          ticks for the beam to grow in and shrink out; 0 is instant
 * @param impactPixels       side of the white impact square, in pixels
 * @param impactLift         how far the white square is lifted off the face
 * @param impactGlowPixels   side of the glow square on the face, in pixels
 * @param impactGlowAlpha    the impact glow's opacity
 * @param impactGlowLift     how far the glow square is lifted off the face (more than the white square's)
 * @param muzzleGlowPixels   side of the small glow cube at the muzzle, in pixels; 0 is off
 */
public record CutterTuning(boolean palPose, double[] handTranslation, double[] handRotation, double[] handScale,
        double[] firstMuzzle, double[] thirdMuzzle, double shoulderDrop, double beamPixels, int coreColour,
        double glowPixels, int glowColour, double glowAlpha, double rampTicks, double impactPixels,
        double impactLift, double impactGlowPixels, double impactGlowAlpha, double impactGlowLift,
        double muzzleGlowPixels) {
    /** The defaults; the hand and muzzle numbers are those of the box turned along the arm (see docs/animating.md). */
    public static final CutterTuning DEFAULTS = new CutterTuning(false,
            new double[] {0.12, -0.32, -0.80}, new double[] {8, 14, 0}, new double[] {0.65, 0.65, 0.65},
            new double[] {0.028, 0.269, 1.164}, new double[] {0.02, 0.00, 1.18}, 0.25,
            CutterRay.BEAM_PIXELS, CutterRay.BEAM_COLOUR, 9, 0xFF6A2A, 0.35, 2, 6, 0.01, 16, 0.4, 0.02, 0);
}
