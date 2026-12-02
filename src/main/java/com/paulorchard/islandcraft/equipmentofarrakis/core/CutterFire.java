package com.paulorchard.islandcraft.equipmentofarrakis.core;

/**
 * One player's firing: starts when the use begins with a worn battery that holds enough, ends when the use does, or
 * the player is put out of action, or the battery runs dry. Told once a tick. No game types.
 */
public final class CutterFire {
    public enum Event { NONE, START, STOP }

    /**
     * @param using    the player is using the Cutter Ray (the long right-click hold)
     * @param alive    alive and not spectating
     * @param holding  the Cutter Ray is in the main hand
     * @param battery  a battery is worn
     * @param charge   its charge
     */
    public record Input(boolean using, boolean alive, boolean holding, boolean battery, int charge) {}

    /**
     * @param reason  why it stopped, for the log
     * @param release the use must be released (the player is still holding the key)
     */
    public record Step(Event event, String reason, boolean release) {
        static final Step NONE = new Step(Event.NONE, "", false);
    }

    private boolean active;

    public boolean active() {
        return active;
    }

    public Step step(Input in) {
        if (!active) {
            if (!in.using() || !in.alive() || !in.holding()) return Step.NONE;
            if (!CutterRay.canStart(in.battery(), in.charge())) return new Step(Event.NONE, "", true);
            active = true;
            return new Step(Event.START, "", false);
        }
        if (!in.alive()) return stop("dead", false);
        if (!in.holding()) return stop("put away", in.using());
        if (!in.using()) return stop("released", false);
        if (!in.battery()) return stop("battery removed", true);
        if (in.charge() <= 0) return stop("battery empty", true);
        return Step.NONE;
    }

    public void reset() {
        active = false;
    }

    private Step stop(String reason, boolean release) {
        active = false;
        return new Step(Event.STOP, reason, release);
    }
}
