package com.paulorchard.islandcraft.equipmentofarrakis.core;

/**
 * Which render types draw the beam, its glow and the impact squares. Vanilla's debug quads are a debug pipeline that
 * a shader pack is not obliged to draw; with a pack in use the beam goes through a type the pack has its own program
 * for. No game types.
 */
public final class BeamPath {
    /** The candidate sets of render types. */
    public enum Kind {
        /** Vanilla's debug quads: unlit, vertex colour, alpha blended, no depth write. */
        DEBUG,
        /** The beacon beam's: opaque for the core and the white square, its translucent form for the glows. */
        BEACON,
        /** Lightning's: vertex colour, additive. */
        LIGHTNING,
        /** The glowing eyes': emissive entity, a plain white texture of our own. */
        EYES
    }

    /** With no shader pack. */
    public static final Kind PLAIN = Kind.DEBUG;
    /** With a shader pack in use. */
    public static final Kind SHADERS = Kind.BEACON;

    private BeamPath() {}

    public static Kind choose(boolean shaderPackInUse) {
        return shaderPackInUse ? SHADERS : PLAIN;
    }
}
