package com.paulorchard.islandcraft.equipmentofarrakis.core;

/**
 * The timing of the shield's states, with the clock passed in as milliseconds. Holds no game types.
 *
 * <p>HIT falls back to UP, DROPPED comes back to UP, and BREAKING ends in OFF, each when its time is up.
 */
public final class ShieldState {
    public enum Phase { OFF, UP, HIT, DROPPED, BREAKING }

    private Phase phase = Phase.OFF;
    private long start;
    private long end;

    /** The phase at this moment, after any timed phase that has run out. */
    public Phase phase(long now) {
        boolean timed = phase == Phase.HIT || phase == Phase.DROPPED || phase == Phase.BREAKING;
        if (timed && now >= end) {
            phase = phase == Phase.BREAKING ? Phase.OFF : Phase.UP;
            start = end;
        }
        return phase;
    }

    /** Milliseconds since the current phase began. For UP, since the last return to it. */
    public long elapsed(long now) {
        phase(now);
        return Math.max(0, now - start);
    }

    /** How far through a timed phase, 0 to 1; 0 for UP and OFF. */
    public float progress(long now) {
        Phase current = phase(now);
        if (current == Phase.UP || current == Phase.OFF || end <= start) return 0;
        return Math.min(1, Math.max(0, (now - start) / (float) (end - start)));
    }

    /** Raises the shield. Does nothing if it is already up, hit or dropped. */
    public boolean on(long now) {
        Phase current = phase(now);
        if (current != Phase.OFF && current != Phase.BREAKING) return false;
        enter(Phase.UP, now, 0);
        return true;
    }

    public void off(long now) {
        enter(Phase.OFF, now, 0);
    }

    /** A hit the shield takes. A dropped shield takes none. */
    public boolean hit(long now, long duration) {
        Phase current = phase(now);
        if (current != Phase.UP && current != Phase.HIT) return false;
        enter(Phase.HIT, now, duration);
        return true;
    }

    /** A shot fired: the shield drops, and another shot restarts the wait. */
    public boolean shot(long now, long duration) {
        Phase current = phase(now);
        if (current == Phase.OFF || current == Phase.BREAKING) return false;
        enter(Phase.DROPPED, now, duration);
        return true;
    }

    /** Breaks the shield; it is off once the animation ends. */
    public boolean breakShield(long now, long duration) {
        Phase current = phase(now);
        if (current == Phase.OFF || current == Phase.BREAKING) return false;
        enter(Phase.BREAKING, now, duration);
        return true;
    }

    private void enter(Phase next, long now, long duration) {
        phase = next;
        start = now;
        end = now + duration;
    }
}
