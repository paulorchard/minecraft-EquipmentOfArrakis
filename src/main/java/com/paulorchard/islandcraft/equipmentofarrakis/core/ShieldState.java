package com.paulorchard.islandcraft.equipmentofarrakis.core;

/**
 * What is drawn for one player's shield: the phase and how far into it, with the clock passed in as milliseconds.
 * The server decides everything; this only follows its signals and times the animations. Holds no game types.
 *
 * <p>HIT falls back to UP, DROPPED comes back to UP, and BREAKING ends in OFF, each when its time is up.
 */
public final class ShieldState {
    public enum Phase { OFF, UP, HIT, DROPPED, BREAKING }

    private Phase phase = Phase.OFF;
    private long start;
    private long end;

    /**
     * @param drop     how long a drop lasts, as the server sent it
     * @param hit      the length of the hit pulse
     * @param breaking the length of the break
     */
    public void apply(ShieldSignal signal, long now, long drop, long hit, long breaking) {
        switch (signal) {
            case OFF -> enter(Phase.OFF, now, 0);
            // Already up (or flashing from a hit): the breathing carries on.
            case UP -> {
                Phase current = phase(now);
                if (current != Phase.UP && current != Phase.HIT) enter(Phase.UP, now, 0);
            }
            case HIT -> enter(Phase.HIT, now, hit);
            case DROP -> enter(Phase.DROPPED, now, drop);
            case BREAK -> enter(Phase.BREAKING, now, breaking);
        }
    }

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

    private void enter(Phase next, long now, long duration) {
        phase = next;
        start = now;
        end = now + duration;
    }
}
