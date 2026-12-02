package com.paulorchard.islandcraft.equipmentofarrakis.core;

/**
 * Takes power at a steady rate from a battery that holds whole points: the fraction of a point owed is kept, and a
 * whole point is taken when it is reached. At 5 a second that is one point every 4 ticks. No game types.
 */
public final class CutterPower {
    private static final int TICKS_PER_SECOND = 20;

    private final double perTick;
    private double owed;

    public CutterPower(double perSecond) {
        this.perTick = perSecond / TICKS_PER_SECOND;
    }

    /** One tick of firing: the whole points to take now. */
    public int tick() {
        owed += perTick;
        int whole = (int) (owed + 1e-9);
        owed -= whole;
        return whole;
    }

    public void reset() {
        owed = 0;
    }
}
