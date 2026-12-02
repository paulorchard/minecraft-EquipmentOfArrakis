package com.paulorchard.islandcraft.equipmentofarrakis.core;

/**
 * How much of its full thickness a beam has, so that it grows in when the use starts and shrinks out when it stops.
 * One per player, stepped once per client tick; the drawing asks for the factor between two ticks. No game types.
 */
public final class BeamRamp {
    private double before;
    private double now;

    /** One tick: towards full while firing, towards nothing while not, {@code 1 / rampTicks} each tick. */
    public void tick(boolean firing, double rampTicks) {
        before = now;
        double step = rampTicks <= 0 ? 1 : 1 / rampTicks;
        now = firing ? Math.min(1, now + step) : Math.max(0, now - step);
    }

    /** The factor between the last two ticks, {@code partial} in 0..1. */
    public double factor(double partial) {
        return before + (now - before) * partial;
    }

    /** Anything still to draw: the beam is on, or still shrinking. */
    public boolean visible() {
        return now > 0 || before > 0;
    }

    public void reset() {
        before = 0;
        now = 0;
    }
}
