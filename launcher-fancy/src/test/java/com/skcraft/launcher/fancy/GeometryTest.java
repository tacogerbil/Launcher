package com.skcraft.launcher.fancy;

import org.junit.Test;

import java.awt.Rectangle;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class GeometryTest {

    @Test
    public void selectedCardIsCentredLargestAndPaintedLast() {
        List<CarouselGeometry.Slot> slots = CarouselGeometry.layout(1280, 370, 5, 2);
        CarouselGeometry.Slot last = slots.get(slots.size() - 1);
        assertTrue(last.isSelected());
        assertEquals(2, last.getIndex());
        assertEquals(640, last.getBounds().x + last.getBounds().width / 2);
        for (CarouselGeometry.Slot s : slots) {
            assertTrue(s.isSelected() || s.getBounds().width < last.getBounds().width);
        }
        assertEquals(3, slots.size()); // 16:9 cards: selected + one each side
    }

    @Test
    public void sideCardsPartlyVisibleAndNeverOffscreenEntirely() {
        List<CarouselGeometry.Slot> slots = CarouselGeometry.layout(1280, 370, 20, 10);
        boolean partial = false;
        for (CarouselGeometry.Slot s : slots) {
            Rectangle b = s.getBounds();
            assertTrue(b.x < 1280 && b.x + b.width > 0);
            partial |= b.x < 0 || b.x + b.width > 1280;
        }
        assertTrue(partial);
        assertTrue(slots.size() < 20);
    }

    @Test
    public void hitTestPrefersNearestCardAndMissesGaps() {
        List<CarouselGeometry.Slot> slots = CarouselGeometry.layout(1280, 370, 3, 1);
        assertEquals(1, CarouselGeometry.indexAt(slots, 640, 185));
        assertEquals(0, CarouselGeometry.indexAt(slots, 20 + 150, 185));
        assertEquals(-1, CarouselGeometry.indexAt(slots, 640, 2));
        assertTrue(CarouselGeometry.layout(100, 100, 0, 0).isEmpty());
    }

    @Test
    public void mainAreasFitInsideWindowAndDoNotOverlap() {
        int[][] sizes = {{1280, 800}, {1920, 1080}, {1024, 640}};
        for (int[] size : sizes) {
            MainGeometry g = MainGeometry.compute(size[0], size[1]);
            Rectangle window = new Rectangle(0, 0, size[0], size[1]);
            assertTrue(window.contains(g.carousel) && window.contains(g.news) && window.contains(g.bar));
            assertFalse(g.carousel.intersects(g.news));
            assertFalse(g.news.intersects(g.bar));
            assertTrue(g.news.height > 80);
        }
    }

    @Test
    public void scaleFollowsHeightWithinLimits() {
        assertEquals(1.0, UiScale.forHeight(800), 0.001);
        assertEquals(1.35, UiScale.forHeight(1080), 0.001);
        assertEquals(0.65, UiScale.forHeight(100), 0.001);
        assertEquals(0.65, UiScale.forSize(640, 800), 0.001);
        assertEquals(1.0, UiScale.forSize(1920, 800), 0.001);
        assertEquals(2.4, UiScale.forHeight(5000), 0.001);
    }

    @Test
    public void topRightButtonsStayClearOfCardsAndArrows() {
        int[][] sizes = {{1280, 800}, {1280, 720}, {1920, 1080}, {1024, 640}, {640, 345}};
        for (int[] size : sizes) {
            for (boolean fullscreen : new boolean[]{false, true}) {
                MainGeometry g = MainGeometry.compute(size[0], size[1], fullscreen);
                Rectangle window = new Rectangle(0, 0, size[0], size[1]);
                assertTrue(window.contains(g.fullscreenButton));
                if (fullscreen) {
                    assertTrue(window.contains(g.closeButton));
                    assertFalse(g.fullscreenButton.intersects(g.closeButton));
                }
                List<CarouselGeometry.Slot> slots = CarouselGeometry.layout(
                        g.carousel.width, g.carousel.height, 6, 2);
                for (CarouselGeometry.Slot slot : slots) {
                    Rectangle card = new Rectangle(slot.getBounds());
                    card.translate(g.carousel.x, g.carousel.y);
                    assertFalse("fullscreen button overlaps card at " + size[0] + "x" + size[1],
                            g.fullscreenButton.intersects(card));
                    if (fullscreen) {
                        assertFalse("close button overlaps card at " + size[0] + "x" + size[1],
                                g.closeButton.intersects(card));
                    }
                }
                int arrowSide = Math.max(28, Math.min(g.carousel.height / 5, 72));
                int arrowY = g.carousel.y + (g.carousel.height - arrowSide) / 2;
                int arrowEdge = Math.max(8, arrowSide / 3);
                Rectangle rightArrow = new Rectangle(g.carousel.width - arrowSide - arrowEdge, arrowY,
                        arrowSide, arrowSide);
                assertFalse(g.fullscreenButton.intersects(rightArrow));
                if (fullscreen) {
                    assertFalse(g.closeButton.intersects(rightArrow));
                }
            }
        }
    }
}
