package com.paulorchard.islandcraft.equipmentofarrakis.core;

import java.util.Objects;

/**
 * Mining progress on one target: adds what a tick of the tool does (the game's own destroy progress), starts over on
 * another target, and says when the target breaks. No game types.
 *
 * @param <T> what is mined (a block position)
 */
public final class CutterMining<T> {
    private T target;
    private float progress;
    private int ticks;

    /**
     * @param next    what the ray points at, or null for nothing that can be mined
     * @param perTick the progress this tick adds on it, 0 or less if it cannot be mined
     * @return true when it breaks now (the progress is then reset)
     */
    public boolean tick(T next, float perTick) {
        if (next == null || perTick <= 0) {
            reset();
            return false;
        }
        if (!Objects.equals(next, target)) {
            reset();
            target = next;
        }
        ticks++;
        progress += perTick;
        if (progress < 1) return false;
        reset();
        return true;
    }

    /** Ticks spent on the current target; after a break, read it with {@link #lastTicks()}. */
    public int ticks() {
        return ticks;
    }

    /** The crack stage the game shows, 0 to 9, or -1 when nothing is being mined. */
    public int stage() {
        return target == null ? -1 : Math.min(9, (int) (progress * 10));
    }

    public T target() {
        return target;
    }

    public void reset() {
        if (ticks > 0) lastTicks = ticks;
        target = null;
        progress = 0;
        ticks = 0;
    }

    private int lastTicks;

    /** How many ticks the target mined last took, whether it broke or was left. */
    public int lastTicks() {
        return lastTicks;
    }
}
