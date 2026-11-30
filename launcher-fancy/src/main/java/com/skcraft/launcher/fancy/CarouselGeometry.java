package com.skcraft.launcher.fancy;

import lombok.Value;

import java.awt.Rectangle;
import java.util.ArrayList;
import java.util.List;

/** Pure: where each card of the carousel sits. The selected card is centred and larger; the others peek in at the sides. */
public final class CarouselGeometry {

    private static final double ASPECT = 16.0 / 9.0;
    private static final double SELECTED_HEIGHT = 0.9;
    private static final double SIDE_SCALE = 0.78;
    private static final double GAP = 0.05;

    private CarouselGeometry() {
    }

    /** One visible card. */
    @Value
    public static class Slot {
        int index;
        Rectangle bounds;
        boolean selected;
    }

    /**
     * Lays out the cards.
     *
     * @return the visible slots in paint order (farthest first, the selected card last)
     */
    public static List<Slot> layout(int width, int height, int count, int selected) {
        List<Slot> slots = new ArrayList<>();
        if (count <= 0 || width <= 0 || height <= 0) {
            return slots;
        }
        int selH = (int) (height * SELECTED_HEIGHT);
        int selW = (int) (selH * ASPECT);
        if (selW > width * 0.6) {
            selW = (int) (width * 0.6);
            selH = (int) (selW / ASPECT);
        }
        int sideW = (int) (selW * SIDE_SCALE);
        int sideH = (int) (selH * SIDE_SCALE);
        int gap = Math.max(4, (int) (selW * GAP));
        int cx = width / 2;
        int cy = height / 2;
        for (int distance = Math.max(selected, count - 1 - selected); distance >= 1; distance--) {
            addSide(slots, selected - distance, -distance, cx, cy, selW, sideW, sideH, gap, width, count);
            addSide(slots, selected + distance, distance, cx, cy, selW, sideW, sideH, gap, width, count);
        }
        slots.add(new Slot(selected, new Rectangle(cx - selW / 2, cy - selH / 2, selW, selH), true));
        return slots;
    }

    private static void addSide(List<Slot> slots, int index, int offset, int cx, int cy, int selW, int sideW,
            int sideH, int gap, int width, int count) {
        if (index < 0 || index >= count) {
            return;
        }
        int steps = Math.abs(offset) - 1;
        int centre = (selW / 2) + gap + (sideW / 2) + steps * (sideW + gap);
        int centreX = cx + (offset < 0 ? -centre : centre);
        Rectangle r = new Rectangle(centreX - sideW / 2, cy - sideH / 2, sideW, sideH);
        if (r.x < width && r.x + r.width > 0) {
            slots.add(new Slot(index, r, false));
        }
    }

    /** The index of the card under a point, or -1. Later (nearer) slots win. */
    public static int indexAt(List<Slot> slots, int x, int y) {
        for (int i = slots.size() - 1; i >= 0; i--) {
            if (slots.get(i).getBounds().contains(x, y)) {
                return slots.get(i).getIndex();
            }
        }
        return -1;
    }
}
