package com.paulorchard.islandcraft.equipmentofarrakis.core;

/** What a worm attack hides. Holds no game types and remembers nothing, so each answer is for this moment only. */
public final class WormRules {
    /** How a player is to be drawn. */
    public enum Draw {
        /** As ever. */
        NORMAL,
        /** The body as it is, with nothing held or worn. */
        NO_GEAR,
        /** Nothing of the player at all. */
        NOTHING
    }

    private static final String CHAT_LAYER = "minecraft:chat";

    private WormRules() {}

    /** @param freezeAmount the freeze modifier's amount, 0 when there is none */
    public static boolean slowedToZero(double freezeAmount) {
        return freezeAmount <= -1 + 1.0e-6;
    }

    /** Every HUD layer but chat goes while the view is the death camera's. */
    public static boolean hidesHudLayer(boolean deathView, String layer) {
        return deathView && !CHAT_LAYER.equals(layer);
    }

    /**
     * The local player's gear goes with the death camera. Another player's, whose view we cannot know, goes when they
     * are both invisible and held at zero; invisibility alone is vanilla's business.
     */
    public static boolean hidesGear(boolean localPlayer, boolean deathView, boolean invisible, double freezeAmount) {
        return localPlayer ? deathView : invisible && slowedToZero(freezeAmount);
    }

    /**
     * @param bodyUnseen the viewer would not see the body anyway, so nothing of the player need be drawn
     * @param hideBody the config switch, for the local player only
     */
    public static Draw draw(boolean hidesGear, boolean bodyUnseen, boolean hideBody) {
        if (!hidesGear) return Draw.NORMAL;
        return bodyUnseen || hideBody ? Draw.NOTHING : Draw.NO_GEAR;
    }
}
