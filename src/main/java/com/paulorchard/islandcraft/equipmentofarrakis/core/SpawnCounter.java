package com.paulorchard.islandcraft.equipmentofarrakis.core;

/** A rate per second turned into whole things per tick, the fraction kept for the next tick. */
public final class SpawnCounter {
    private double carry;

    /** How many to make now, for {@code rate} per second over {@code seconds}. */
    public int take(double rate, double seconds) {
        carry += Math.max(0, rate) * seconds;
        // A hair over, so that sums such as 20 × 0.45 come to 9 and not 8.999…
        int n = (int) Math.floor(carry + 1e-9);
        carry = Math.max(0, carry - n);
        return n;
    }

    public void reset() {
        carry = 0;
    }
}
