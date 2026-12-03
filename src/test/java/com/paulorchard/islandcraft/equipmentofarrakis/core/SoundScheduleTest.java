package com.paulorchard.islandcraft.equipmentofarrakis.core;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SoundScheduleTest {
    private static CutterSounds one(CutterSounds.Layer layer) {
        return new CutterSounds(List.of(layer), 0.05, 0.1);
    }

    @Test
    void everyNPlaysOnTicksNTwoNThreeN() {
        SoundSchedule s = new SoundSchedule(one(CutterSounds.Layer.every("a", 1, 1, 3, false)));
        List<Integer> ticks = new ArrayList<>();
        for (int t = 1; t <= 12; t++) {
            if (!s.tick(true, i -> false, () -> 0.5).plays().isEmpty()) ticks.add(t);
        }
        assertEquals(List.of(3, 6, 9, 12), ticks);
    }

    @Test
    void everyPitchIsJitteredByFivePercent() {
        SoundSchedule s = new SoundSchedule(one(CutterSounds.Layer.every("a", 1, 1.55, 1, false)));
        assertEquals(1.55 * 0.95, s.tick(true, i -> false, () -> 0).plays().get(0).pitch(), 1e-9);
        assertEquals(1.55 * 1.05, s.tick(true, i -> false, () -> 1).plays().get(0).pitch(), 1e-9);
    }

    @Test
    void chanceWithAFixedSeedPlaysAboutThatOften() {
        SoundSchedule s = new SoundSchedule(one(CutterSounds.Layer.chance("a", 1, 1, 0.09, true)));
        Random random = new Random(42);
        int plays = 0;
        for (int t = 0; t < 20000; t++) {
            for (SoundSchedule.Play p : s.tick(true, i -> false, random::nextDouble).plays()) {
                plays++;
                assertTrue(p.pitch() >= 0.9 - 1e-9 && p.pitch() <= 1.1 + 1e-9, "pitch " + p.pitch());
            }
        }
        assertEquals(0.09, plays / 20000.0, 0.01);
        SoundSchedule again = new SoundSchedule(one(CutterSounds.Layer.chance("a", 1, 1, 0.09, true)));
        Random same = new Random(42);
        int replay = 0;
        for (int t = 0; t < 20000; t++) replay += again.tick(true, i -> false, same::nextDouble).plays().size();
        assertEquals(plays, replay, "the same seed gives the same plays");
    }

    @Test
    void theLoopRestartsWhenItEnds() {
        SoundSchedule s = new SoundSchedule(one(CutterSounds.Layer.loop("a", 1, 1, true)));
        boolean[] playing = {false};
        assertEquals(1, s.tick(true, i -> playing[0], () -> 0.5).plays().size(), "starts");
        playing[0] = true;
        for (int t = 0; t < 30; t++) assertTrue(s.tick(true, i -> playing[0], () -> 0.5).plays().isEmpty());
        playing[0] = false;
        SoundSchedule.Step step = s.tick(true, i -> playing[0], () -> 0.5);
        assertEquals(1, step.plays().size(), "ended: plays again at once");
        assertEquals(1.0, step.plays().get(0).pitch(), "a loop is not jittered");
    }

    @Test
    void needsBlockLayersAreSilentIntoTheSkyAndTheirLoopStops() {
        CutterSounds sounds = new CutterSounds(List.of(
                CutterSounds.Layer.every("roar", 1, 1, 1, false),
                CutterSounds.Layer.chance("fizz", 1, 1, 1.0, true),
                CutterSounds.Layer.loop("crackle", 1, 1, true)), 0.05, 0.1);
        SoundSchedule s = new SoundSchedule(sounds);
        SoundSchedule.Step sky = s.tick(false, i -> i == 2, () -> 0.5);
        assertEquals(1, sky.plays().size());
        assertEquals(0, sky.plays().get(0).layer());
        assertEquals(List.of(2), sky.stopLoops());
        SoundSchedule.Step rock = s.tick(true, i -> false, () -> 0.5);
        assertEquals(3, rock.plays().size());
        assertTrue(rock.stopLoops().isEmpty());
    }

    @Test
    void stoppingEndsPlaysStopsLoopsAndRestartsTheCount() {
        CutterSounds sounds = new CutterSounds(List.of(
                CutterSounds.Layer.every("roar", 1, 1, 3, false),
                CutterSounds.Layer.loop("crackle", 1, 1, true)), 0.05, 0.1);
        SoundSchedule s = new SoundSchedule(sounds);
        s.tick(true, i -> false, () -> 0.5);
        s.tick(true, i -> true, () -> 0.5);
        assertTrue(s.firing());
        assertEquals(List.of(1), s.stop(i -> true));
        assertFalse(s.firing());
        List<Integer> ticks = new ArrayList<>();
        for (int t = 1; t <= 6; t++) {
            if (s.tick(true, i -> true, () -> 0.5).plays().stream().anyMatch(p -> p.layer() == 0)) ticks.add(t);
        }
        assertEquals(List.of(3, 6), ticks, "the count starts again from the new firing");
    }

    @Test
    void theDefaultsAreTheOwnersMix() {
        CutterSounds d = CutterSounds.DEFAULTS;
        assertEquals(6, d.layers().size());
        CutterSounds.Layer fire = d.layers().get(0);
        assertEquals("minecraft:block.fire.ambient", fire.event());
        assertEquals(CutterSounds.Mode.EVERY, fire.mode());
        assertEquals(3, fire.everyTicks());
        assertFalse(fire.needsBlock());
        assertEquals(CutterSounds.Mode.LOOP, d.layers().get(3).mode());
        assertTrue(d.layers().get(3).needsBlock());
        assertEquals(25, d.layers().get(5).everyTicks());
        assertFalse(d.layers().get(5).needsBlock());
        assertEquals(0.05, d.pitchJitterEvery());
        assertEquals(0.1, d.pitchJitterChance());
    }
}
