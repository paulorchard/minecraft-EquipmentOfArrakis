package com.paulorchard.islandcraft.equipmentofarrakis.core;

/** When the "shield up" marker is wanted, and when it needs topping up. No game types. */
public final class MarkerRule {
    /** How long one application lasts: 30 s. */
    public static final int DURATION_TICKS = 600;
    /** Topped up when this little is left, so a refresh is sent about once every 20 s, not every tick. */
    public static final int REFRESH_BELOW_TICKS = 200;

    private MarkerRule() {}

    /** Exactly the times the shield protects: up, and not dropped. */
    public static boolean wanted(ShieldRules.Mode mode, int droppedTicks) {
        return mode == ShieldRules.Mode.UP && droppedTicks <= 0;
    }

    /** @param remainingTicks what is left of the marker, or a negative number if it is not on */
    public static boolean needsRefresh(int remainingTicks) {
        return remainingTicks < REFRESH_BELOW_TICKS;
    }
}
