package com.paulorchard.islandcraft.equipmentofarrakis.core;

import java.util.ArrayList;
import java.util.List;
import java.util.function.DoubleSupplier;
import java.util.function.IntPredicate;

/**
 * Which of the Cutter Ray's sound layers start on each tick of one player's firing, and which loops stop. No game
 * types: the random numbers (0 to 1) and whether each loop is still playing come in, plays and stops go out.
 */
public final class SoundSchedule {
    /** A layer starts a sound this tick, at this pitch. */
    public record Play(int layer, double pitch) {}

    /** One tick's decisions: what starts, and which layers' loops are to stop. */
    public record Step(List<Play> plays, List<Integer> stopLoops) {}

    private final CutterSounds sounds;
    /** Ticks since firing started: 1 on the first tick of firing. 0 while not firing. */
    private int tick;

    public SoundSchedule(CutterSounds sounds) {
        this.sounds = sounds;
    }

    public boolean firing() {
        return tick > 0;
    }

    /**
     * One tick of firing.
     *
     * @param hitsBlock   the beam ends on a block (not in the air)
     * @param loopPlaying whether layer {@code i}'s loop sound is still playing
     * @param random      0 to 1, as many as needed
     */
    public Step tick(boolean hitsBlock, IntPredicate loopPlaying, DoubleSupplier random) {
        tick++;
        List<Play> plays = new ArrayList<>();
        List<Integer> stops = new ArrayList<>();
        List<CutterSounds.Layer> layers = sounds.layers();
        for (int i = 0; i < layers.size(); i++) {
            CutterSounds.Layer layer = layers.get(i);
            if (layer.needsBlock() && !hitsBlock) {
                if (layer.mode() == CutterSounds.Mode.LOOP && loopPlaying.test(i)) stops.add(i);
                continue;
            }
            switch (layer.mode()) {
                case EVERY -> {
                    if (layer.everyTicks() > 0 && tick % layer.everyTicks() == 0) {
                        plays.add(new Play(i, jitter(layer.pitch(), sounds.pitchJitterEvery(), random.getAsDouble())));
                    }
                }
                case CHANCE -> {
                    if (random.getAsDouble() < layer.chancePerTick()) {
                        plays.add(new Play(i, jitter(layer.pitch(), sounds.pitchJitterChance(), random.getAsDouble())));
                    }
                }
                case LOOP -> {
                    if (!loopPlaying.test(i)) plays.add(new Play(i, layer.pitch()));
                }
            }
        }
        return new Step(plays, stops);
    }

    /**
     * Firing stopped (or the beam was hidden): no more plays, and every loop that is playing stops. One-shot sounds
     * already playing are left to finish. The next firing starts its count again.
     */
    public List<Integer> stop(IntPredicate loopPlaying) {
        tick = 0;
        List<Integer> stops = new ArrayList<>();
        List<CutterSounds.Layer> layers = sounds.layers();
        for (int i = 0; i < layers.size(); i++) {
            if (layers.get(i).mode() == CutterSounds.Mode.LOOP && loopPlaying.test(i)) stops.add(i);
        }
        return stops;
    }

    /** {@code pitch × (1 ± jitter)}, from {@code u} 0 to 1. */
    public static double jitter(double pitch, double jitter, double u) {
        return pitch * (1 + jitter * (2 * u - 1));
    }
}
