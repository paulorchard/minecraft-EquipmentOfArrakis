package com.paulorchard.islandcraft.equipmentofarrakis.core;

/**
 * Every id of Worms of Arrakis that is read here, and nowhere else. Worms offers no events or packets, so these are
 * matched by name: a rename there breaks this silently. See {@code docs/worms.md}.
 */
public final class WormSignals {
    /** Transient {@code movement_speed} modifier of the freeze, {@code ADD_MULTIPLIED_TOTAL}, from 0 down to -1. */
    public static final String FREEZE_MODIFIER = "islandcraft_wormsofarrakis:freeze_speed";

    /** Entity type of the camera the death scene is seen from. */
    public static final String DEATH_CAMERA = "islandcraft_wormsofarrakis:arrakis_death_camera";

    private WormSignals() {}
}
