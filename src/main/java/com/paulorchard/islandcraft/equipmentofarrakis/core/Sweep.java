package com.paulorchard.islandcraft.equipmentofarrakis.core;

/**
 * The stripe texture's horizontal coordinate for a vertex, in the space the shimmer is laid out in. The texture
 * repeats, with its stripe at 0.5 of each repeat.
 */
@FunctionalInterface
public interface Sweep {
    float u(float x, float y, float z);

    /** One coordinate everywhere, in the middle of the stripe: an even wash. */
    static Sweep flat() {
        return (x, y, z) -> 0.5F;
    }

    /** The held item's stripe: slanted, travelling up the item's diagonal. */
    static Sweep item(float phase, float spacing) {
        return (x, y, z) -> ShimmerLook.sweep(x, y, z, phase, spacing);
    }

    /**
     * The body's stripe: level, so that it crosses every limb at the same height and reads as one sweep over the
     * whole player.
     *
     * @param phase   how far through one sweep, 0 to 1
     * @param spacing height between one stripe and the next, in blocks
     * @param up      whether the stripe travels towards +y
     */
    static Sweep body(float phase, float spacing, boolean up) {
        return (x, y, z) -> (up ? y : -y) / spacing - phase;
    }
}
