package com.paulorchard.islandcraft.equipmentofarrakis.core;

/**
 * Whether the Cutter Ray's held pose is on one player, and how much of it shows. Told once a tick what the player is
 * doing; the animation file draws the pose. No game types.
 */
public final class HeldPose {
    /** Blending in, and blending back to the normal pose, take this long. */
    public static final int BLEND_TICKS = 3;

    public enum Action {
        NONE,
        /** Play the pose from its start. */
        START,
        /** The blend back is over: take the animation off. */
        FINISH,
        /** Take the animation off at once, without blending. */
        STOP
    }

    /**
     * @param gone    dead, removed, spectating, or their gear is hidden (a worm's death view)
     * @param holding the main hand holds the Cutter Ray
     */
    public record Input(boolean gone, boolean holding) {}

    private enum Phase { IDLE, UP, LOWERING }

    private Phase phase = Phase.IDLE;
    private int ticks;
    private float from;

    public Action tick(Input in) {
        if (in.gone()) {
            if (phase == Phase.IDLE) return Action.NONE;
            phase = Phase.IDLE;
            return Action.STOP;
        }
        switch (phase) {
            case IDLE:
                if (!in.holding()) return Action.NONE;
                enter(Phase.UP, 0);
                return Action.START;
            case UP:
                if (in.holding()) {
                    ticks++;
                } else {
                    enter(Phase.LOWERING, weight(0));
                }
                return Action.NONE;
            default:
                if (in.holding()) {
                    // Picked up again part way down: come back up from where it is, without replaying.
                    enter(Phase.UP, weight(0));
                    return Action.NONE;
                }
                if (++ticks < BLEND_TICKS) return Action.NONE;
                phase = Phase.IDLE;
                return Action.FINISH;
        }
    }

    private void enter(Phase next, float weight) {
        phase = next;
        from = weight;
        ticks = 0;
    }

    public void reset() {
        phase = Phase.IDLE;
    }

    /** Another animation took the place of the one playing: blend it in from the normal pose, as at the start. */
    public void restart() {
        if (phase != Phase.IDLE) enter(Phase.UP, 0);
    }

    /** Whether the animation is on the player at all, the blend back included. */
    public boolean drawing() {
        return phase != Phase.IDLE;
    }

    /** How much of the animation shows, the rest being the player's normal pose. */
    public float weight(float partialTick) {
        float t = Math.min(1, (ticks + partialTick) / BLEND_TICKS);
        return switch (phase) {
            case IDLE -> 0;
            case UP -> from + (1 - from) * t;
            case LOWERING -> from * (1 - (float) ((1 - Math.cos(Math.PI * t)) / 2));
        };
    }
}
