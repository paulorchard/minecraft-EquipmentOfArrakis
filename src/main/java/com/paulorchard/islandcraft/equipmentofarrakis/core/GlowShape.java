package com.paulorchard.islandcraft.equipmentofarrakis.core;

import java.util.ArrayList;
import java.util.List;

/**
 * The glow's geometry in GUI pixels, with x measured from the screen's centre and y from its bottom edge
 * (so on-screen y is negative). It covers only pixels outside the hotbar and the off-hand slot.
 */
public final class GlowShape {
    public enum Offhand { NONE, LEFT, RIGHT }

    /** A rectangle, end-exclusive, and its share of the glow's opacity. */
    public record Cell(int x0, int y0, int x1, int y1, float intensity) {}

    /** The visible parts of vanilla's hotbar and off-hand sprites. */
    private static final int[] HOTBAR = {-91, -22, 91, 0};
    private static final int[] OFFHAND_LEFT = {-120, -22, -98, 0};
    private static final int[] OFFHAND_RIGHT = {98, -22, 120, 0};

    private static final int FRAGMENT_WIDTH = 13;
    private static final int FRAGMENT_HEIGHT = 11;

    private GlowShape() {}

    public static List<Cell> build(Offhand offhand, int thickness) {
        List<int[]> boxes = new ArrayList<>();
        boxes.add(HOTBAR);
        if (offhand == Offhand.LEFT) boxes.add(OFFHAND_LEFT);
        if (offhand == Offhand.RIGHT) boxes.add(OFFHAND_RIGHT);

        int minX = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE;
        int minY = 0;
        for (int[] box : boxes) {
            minX = Math.min(minX, box[0] - thickness);
            maxX = Math.max(maxX, box[2] + thickness);
            minY = Math.min(minY, box[1] - thickness);
        }

        // Runs along each row, grown downwards while the row below repeats them.
        List<Cell> done = new ArrayList<>();
        List<Cell> open = new ArrayList<>();
        for (int y = minY; y < 0; y++) {
            List<Cell> next = new ArrayList<>();
            int runStart = minX;
            float run = intensity(boxes, minX, y, thickness);
            for (int x = minX + 1; x <= maxX; x++) {
                float here = x == maxX ? -1 : intensity(boxes, x, y, thickness);
                if (here == run) continue;
                if (run > 0) next.add(extend(open, runStart, x, y, run));
                runStart = x;
                run = here;
            }
            done.addAll(open);
            open = next;
        }
        done.addAll(open);
        return List.copyOf(done);
    }

    private static Cell extend(List<Cell> open, int x0, int x1, int y, float intensity) {
        for (int i = 0; i < open.size(); i++) {
            Cell above = open.get(i);
            if (above.x0() == x0 && above.x1() == x1 && above.intensity() == intensity) {
                open.remove(i);
                return new Cell(x0, above.y0(), x1, y + 1, intensity);
            }
        }
        return new Cell(x0, y, x1, y + 1, intensity);
    }

    /** The share of the glow at one pixel: 1 against a box, falling to 0 at the thickness. */
    private static float intensity(List<int[]> boxes, int x, int y, int thickness) {
        double nearest = Double.MAX_VALUE;
        for (int[] box : boxes) {
            double dx = Math.max(0, Math.max(box[0] - (x + 0.5), (x + 0.5) - box[2]));
            double dy = Math.max(0, Math.max(box[1] - (y + 0.5), (y + 0.5) - box[3]));
            if (dx == 0 && dy == 0) return 0;
            nearest = Math.min(nearest, Math.hypot(dx, dy));
        }
        double left = 1 - (nearest - 0.5) / thickness;
        if (left <= 0) return 0;
        // Stepped, so that neighbouring pixels share a rectangle.
        return (float) (Math.ceil(Math.pow(left, 1.3) * 16) / 16);
    }

    /** One piece of the broken glow: its cells move and fade together. */
    public record Fragment(int column, int row, List<Cell> cells) {}

    public static List<Fragment> fragments(List<Cell> cells) {
        List<Fragment> fragments = new ArrayList<>();
        for (Cell cell : cells) {
            for (int column = Math.floorDiv(cell.x0(), FRAGMENT_WIDTH); column * FRAGMENT_WIDTH < cell.x1(); column++) {
                for (int row = Math.floorDiv(cell.y0(), FRAGMENT_HEIGHT); row * FRAGMENT_HEIGHT < cell.y1(); row++) {
                    Cell part = new Cell(
                            Math.max(cell.x0(), column * FRAGMENT_WIDTH),
                            Math.max(cell.y0(), row * FRAGMENT_HEIGHT),
                            Math.min(cell.x1(), (column + 1) * FRAGMENT_WIDTH),
                            Math.min(cell.y1(), (row + 1) * FRAGMENT_HEIGHT),
                            cell.intensity());
                    find(fragments, column, row).cells().add(part);
                }
            }
        }
        return fragments;
    }

    private static Fragment find(List<Fragment> fragments, int column, int row) {
        for (Fragment fragment : fragments) {
            if (fragment.column() == column && fragment.row() == row) return fragment;
        }
        Fragment fragment = new Fragment(column, row, new ArrayList<>());
        fragments.add(fragment);
        return fragment;
    }
}
