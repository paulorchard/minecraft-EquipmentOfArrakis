package com.paulorchard.islandcraft.equipmentofarrakis.core;

/**
 * Every number of the Cutter Ray's look that the owner tunes without a rebuild (the file
 * {@code cutter_ray/tuning.json}). These are the compiled defaults, used when the file is missing or broken.
 * Blocks unless said otherwise; no game types.
 *
 * @param palPose            the Player Animation Library pose is on (the crossbow pose is the base, so default off)
 * @param handTranslation    first-person hand: x (mirrored for a left hand), y, z; the vanilla charged crossbow's
 * @param handRotation       degrees about x, y and z (y and z mirrored for a left hand)
 * @param handScale          scale
 * @param firstMuzzle        first-person muzzle from the camera: right, down, forward
 * @param thirdMuzzle        third-person muzzle in the body frame from the shoulder: right, up, forward
 * @param shoulderDrop       the shoulder is this far below the eye
 * @param beamPixels         beam thickness, in pixels (sixteenths of a block)
 * @param impactPixels       side of the impact square, in pixels
 * @param impactLift         how far the square is lifted off the face
 */
public record CutterTuning(boolean palPose, double[] handTranslation, double[] handRotation, double[] handScale,
        double[] firstMuzzle, double[] thirdMuzzle, double shoulderDrop, double beamPixels, double impactPixels,
        double impactLift) {
    /** Vanilla's charged crossbow in the main hand: the arm offset (0.56, -0.52, -0.72) plus (-0.641864, 0, 0), 10 degrees of y. */
    public static final CutterTuning DEFAULTS = new CutterTuning(false,
            new double[] {-0.081864, -0.52, -0.72}, new double[] {0, 10, 0}, new double[] {1, 1, 1},
            new double[] {0.20, 0.22, 0.55}, new double[] {0.30, 0.00, 0.85}, 0.30,
            CutterRay.BEAM_PIXELS, 6, 0.01);
}
