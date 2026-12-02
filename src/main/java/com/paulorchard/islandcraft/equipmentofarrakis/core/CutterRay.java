package com.paulorchard.islandcraft.equipmentofarrakis.core;

/** Every number of the Cutter Ray's behaviour, in one place. (The pose's numbers are in its animation files.) */
public final class CutterRay {
    /** How far the ray reaches, in blocks: along the player's look, and the length of the beam drawn. */
    public static final double RANGE = 5;
    /** Power taken from the worn battery while firing, per second. */
    public static final double DRAIN_PER_SECOND = 5;
    /** Charge the battery must hold to start firing. */
    public static final int MIN_CHARGE = 5;
    /** The beam is a square cuboid this thick, in pixels (sixteenths of a block). */
    public static final int BEAM_PIXELS = 3;
    /** The beam's colour; it is drawn bright whatever the light. */
    public static final int BEAM_COLOUR = 0xFFFFFF;
    /** Long enough that the use never runs out by itself: a release or the rules end it. */
    public static final int USE_TICKS = 72000;
    /** A refusal is said on the action bar at most this often, since a held key asks again and again. */
    public static final int MESSAGE_GAP_TICKS = 20;

    private CutterRay() {}

    /** Firing starts only with a worn battery that holds at least {@link #MIN_CHARGE}. */
    public static boolean canStart(boolean battery, int charge) {
        return battery && charge >= MIN_CHARGE;
    }
}
