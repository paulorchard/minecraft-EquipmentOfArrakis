package com.paulorchard.islandcraft.equipmentofarrakis.core;

import com.paulorchard.islandcraft.equipmentofarrakis.core.HeldPose.Action;
import com.paulorchard.islandcraft.equipmentofarrakis.core.HeldPose.Input;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HeldPoseTest {
    private static final Input HOLD = new Input(false, true);
    private static final Input FREE = new Input(false, false);
    private static final Input GONE = new Input(true, true);

    @Test
    void nothingHeldNothingDrawn() {
        HeldPose pose = new HeldPose();
        assertEquals(Action.NONE, pose.tick(FREE));
        assertFalse(pose.drawing());
        assertEquals(0, pose.weight(0.5f));
    }

    @Test
    void startsOnceAndBlendsIn() {
        HeldPose pose = new HeldPose();
        assertEquals(Action.START, pose.tick(HOLD));
        assertTrue(pose.drawing());
        assertEquals(0, pose.weight(0), 1e-6);
        assertEquals(Action.NONE, pose.tick(HOLD));
        assertEquals(1f / HeldPose.BLEND_TICKS, pose.weight(0), 1e-6);
        for (int i = 0; i < 5; i++) pose.tick(HOLD);
        assertEquals(1, pose.weight(0), 1e-6);
    }

    @Test
    void releasedBlendsBackThenFinishes() {
        HeldPose pose = new HeldPose();
        pose.tick(HOLD);
        for (int i = 0; i < 5; i++) pose.tick(HOLD);
        assertEquals(Action.NONE, pose.tick(FREE));
        assertTrue(pose.drawing());
        assertEquals(1, pose.weight(0), 1e-6);
        assertEquals(Action.NONE, pose.tick(FREE));
        assertTrue(pose.weight(0) < 1 && pose.weight(0) > 0);
        assertEquals(Action.NONE, pose.tick(FREE));
        assertEquals(Action.FINISH, pose.tick(FREE));
        assertFalse(pose.drawing());
    }

    @Test
    void goneStopsAtOnceWithoutBlend() {
        HeldPose pose = new HeldPose();
        pose.tick(HOLD);
        pose.tick(HOLD);
        assertEquals(Action.STOP, pose.tick(GONE));
        assertFalse(pose.drawing());
        assertEquals(Action.NONE, pose.tick(GONE));
    }

    @Test
    void goneWhileIdleDoesNothing() {
        assertEquals(Action.NONE, new HeldPose().tick(GONE));
    }

    @Test
    void pickedUpAgainDuringTheBlendComesBackWithoutReplaying() {
        HeldPose pose = new HeldPose();
        pose.tick(HOLD);
        for (int i = 0; i < 5; i++) pose.tick(HOLD);
        pose.tick(FREE);
        pose.tick(FREE);
        float lowered = pose.weight(0);
        assertEquals(Action.NONE, pose.tick(HOLD));
        assertEquals(lowered, pose.weight(0), 1e-6);
        assertTrue(pose.drawing());
        for (int i = 0; i < 5; i++) assertEquals(Action.NONE, pose.tick(HOLD));
        assertEquals(1, pose.weight(0), 1e-6);
    }

    @Test
    void goneWhileBlendingBackStopsAtOnce() {
        HeldPose pose = new HeldPose();
        pose.tick(HOLD);
        pose.tick(FREE);
        assertEquals(Action.STOP, pose.tick(GONE));
    }

    @Test
    void aSwitchedAnimationBlendsInAgain() {
        HeldPose pose = new HeldPose();
        pose.restart();
        assertFalse(pose.drawing(), "nothing is playing, nothing to restart");
        pose.tick(HOLD);
        for (int i = 0; i < 5; i++) pose.tick(HOLD);
        assertEquals(1, pose.weight(0), 1e-6);
        pose.restart();
        assertTrue(pose.drawing());
        assertEquals(0, pose.weight(0), 1e-6);
        pose.tick(HOLD);
        assertEquals(1f / HeldPose.BLEND_TICKS, pose.weight(0), 1e-6);
    }
}
