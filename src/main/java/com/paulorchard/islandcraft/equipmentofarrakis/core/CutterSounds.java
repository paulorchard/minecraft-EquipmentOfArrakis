package com.paulorchard.islandcraft.equipmentofarrakis.core;

import java.util.List;
import java.util.Locale;

/**
 * The Cutter Ray's firing sound: vanilla sound events played as layers while the beam is on (the {@code sounds} object
 * of {@code cutter_ray/tuning.json}). The defaults are the owner's sound-board mix. No game types; events are ids.
 *
 * @param pitchJitterEvery  each "every" play's pitch is times 1 ± this
 * @param pitchJitterChance each "chance" play's pitch is times 1 ± this
 */
public record CutterSounds(List<Layer> layers, double pitchJitterEvery, double pitchJitterChance) {
    public enum Mode {
        /** Plays on ticks N, 2N, 3N… after firing starts. */
        EVERY,
        /** Each tick, plays with this probability. */
        CHANCE,
        /** Plays, and when it ends plays again at once, a fresh variant each time. */
        LOOP;

        public static Mode parse(String text) {
            return valueOf(text.trim().toUpperCase(Locale.ROOT));
        }
    }

    /**
     * One layer.
     *
     * @param event         a sound event id, such as {@code minecraft:block.fire.ambient}
     * @param everyTicks    for EVERY: N
     * @param chancePerTick for CHANCE: the probability each tick
     * @param needsBlock    plays only while the beam hits a block (not into the sky)
     */
    public record Layer(String event, double volume, double pitch, Mode mode, int everyTicks, double chancePerTick,
            boolean needsBlock) {
        public static Layer every(String event, double volume, double pitch, int ticks, boolean needsBlock) {
            return new Layer(event, volume, pitch, Mode.EVERY, ticks, 0, needsBlock);
        }

        public static Layer chance(String event, double volume, double pitch, double perTick, boolean needsBlock) {
            return new Layer(event, volume, pitch, Mode.CHANCE, 0, perTick, needsBlock);
        }

        public static Layer loop(String event, double volume, double pitch, boolean needsBlock) {
            return new Layer(event, volume, pitch, Mode.LOOP, 0, 0, needsBlock);
        }
    }

    public static final CutterSounds DEFAULTS = new CutterSounds(List.of(
            Layer.every("minecraft:block.fire.ambient", 0.3, 1.55, 3, false),
            Layer.chance("minecraft:block.fire.extinguish", 0.1, 0.65, 0.01, true),
            Layer.chance("minecraft:item.firecharge.use", 0.1, 0.75, 0.01, true),
            Layer.loop("minecraft:block.campfire.crackle", 0.1, 1.0, true),
            Layer.chance("minecraft:block.pointed_dripstone.drip_lava", 0.4, 1.0, 0.09, true),
            Layer.every("minecraft:block.conduit.ambient", 0.1, 1.0, 25, false)),
            0.05, 0.1);
}
