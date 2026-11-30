package com.paulorchard.islandcraft.equipmentofarrakis.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class GlowTest {
    private static Set<String> pixels(List<GlowShape.Cell> cells) {
        Set<String> pixels = new HashSet<>();
        for (GlowShape.Cell c : cells) {
            for (int x = c.x0(); x < c.x1(); x++) {
                for (int y = c.y0(); y < c.y1(); y++) {
                    assertTrue(pixels.add(x + "," + y), "drawn twice: " + x + "," + y);
                }
            }
        }
        return pixels;
    }

    @Test
    void neverCoversTheHotbarOrOffhandSlot() {
        for (GlowShape.Offhand offhand : GlowShape.Offhand.values()) {
            for (String pixel : pixels(GlowShape.build(offhand, 10))) {
                String[] xy = pixel.split(",");
                int x = Integer.parseInt(xy[0]);
                int y = Integer.parseInt(xy[1]);
                assertTrue(y < 0, "below the screen");
                assertTrue(y < -22 || x < -91 || x >= 91, "on the hotbar: " + pixel);
                if (offhand == GlowShape.Offhand.LEFT) assertTrue(y < -22 || x < -120 || x >= -98, pixel);
                if (offhand == GlowShape.Offhand.RIGHT) assertTrue(y < -22 || x < 98 || x >= 120, pixel);
            }
        }
    }

    @Test
    void reachesTheThicknessAndSurroundsTheOffhandSlot() {
        Set<String> none = pixels(GlowShape.build(GlowShape.Offhand.NONE, 7));
        assertTrue(none.contains("-97,-11"));
        assertTrue(!none.contains("-99,-11"));
        assertTrue(pixels(GlowShape.build(GlowShape.Offhand.LEFT, 7)).contains("-121,-11"));
        assertTrue(pixels(GlowShape.build(GlowShape.Offhand.RIGHT, 7)).contains("120,-11"));
    }

    @Test
    void fragmentsHoldExactlyTheSamePixels() {
        List<GlowShape.Cell> cells = GlowShape.build(GlowShape.Offhand.LEFT, 7);
        List<GlowShape.Cell> parts = GlowShape.fragments(cells).stream().flatMap(f -> f.cells().stream()).toList();
        assertEquals(pixels(cells), pixels(parts));
    }

    @Test
    void fragmentsHaveFallenByTheEnd() {
        for (int column = -9; column < 9; column++) {
            for (int row = -3; row < 0; row++) {
                assertTrue(GlowMotion.offset(column, row, 0.48F)[1] > 0);
            }
        }
    }

    @Test
    void breathingAndFlashEnds() {
        assertEquals(1.0F, GlowMotion.breathe(0, 3, 0.4F), 0.001F);
        assertEquals(0.6F, GlowMotion.breathe(1.5F, 3, 0.4F), 0.001F);
        assertEquals(1.0F, GlowMotion.breathe(3, 3, 0.4F), 0.001F);
        assertEquals(1.0F, GlowMotion.flash(0), 0.001F);
        assertEquals(0.0F, GlowMotion.flash(1), 0.001F);
    }
}
