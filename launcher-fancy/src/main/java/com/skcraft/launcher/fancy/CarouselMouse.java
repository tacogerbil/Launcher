package com.skcraft.launcher.fancy;

import com.skcraft.launcher.Instance;
import com.skcraft.launcher.swing.PopupMouseAdapter;

import javax.swing.Timer;
import java.awt.Cursor;
import java.awt.Point;
import java.awt.event.MouseEvent;
import java.awt.event.MouseWheelEvent;
import java.awt.event.MouseWheelListener;

/**
 * Mouse handling for the carousel: click selects, double-click launches, right-click or press-and-hold opens the
 * popup menu, the wheel moves the selection.
 */
final class CarouselMouse extends PopupMouseAdapter implements MouseWheelListener {

    private static final int LONG_PRESS_MS = 600;
    private static final int SLOP = 10;

    private final CardCarousel carousel;
    private final CarouselListener listener;
    private final Timer longPress;
    private Point pressPoint;
    private boolean longPressFired;

    CarouselMouse(CardCarousel carousel, CarouselListener listener) {
        this.carousel = carousel;
        this.listener = listener;
        this.longPress = new Timer(LONG_PRESS_MS, e -> fireLongPress());
        this.longPress.setRepeats(false);
    }

    @Override
    public void mousePressed(MouseEvent e) {
        super.mousePressed(e);
        longPressFired = false;
        if (!e.isPopupTrigger() && carousel.getIndexAt(e.getX(), e.getY()) >= 0) {
            pressPoint = e.getPoint();
            longPress.restart();
        }
    }

    @Override
    public void mouseReleased(MouseEvent e) {
        longPress.stop();
        super.mouseReleased(e);
    }

    @Override
    public void mouseDragged(MouseEvent e) {
        if (pressPoint != null && pressPoint.distance(e.getPoint()) > SLOP) {
            longPress.stop();
        }
    }

    @Override
    public void mouseMoved(MouseEvent e) {
        boolean overCard = carousel.getIndexAt(e.getX(), e.getY()) >= 0;
        carousel.setCursor(Cursor.getPredefinedCursor(overCard ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
    }

    @Override
    public void mouseClicked(MouseEvent e) {
        if (longPressFired || e.isPopupTrigger() || e.getButton() != MouseEvent.BUTTON1) {
            return;
        }
        int index = carousel.getIndexAt(e.getX(), e.getY());
        if (index < 0) {
            return;
        }
        carousel.select(index);
        if (e.getClickCount() == 2) {
            listener.launchRequested(carousel.getSelectedInstance());
        }
    }

    @Override
    protected void showPopup(MouseEvent e) {
        longPress.stop();
        int index = carousel.getIndexAt(e.getX(), e.getY());
        if (index >= 0) {
            carousel.select(index);
        }
        Instance selected = index >= 0 ? carousel.getSelectedInstance() : null;
        listener.menuRequested(carousel, e.getX(), e.getY(), selected);
    }

    private void fireLongPress() {
        longPressFired = true;
        int index = carousel.getIndexAt(pressPoint.x, pressPoint.y);
        if (index >= 0) {
            carousel.select(index);
            listener.menuRequested(carousel, pressPoint.x, pressPoint.y, carousel.getSelectedInstance());
        }
    }

    @Override
    public void mouseWheelMoved(MouseWheelEvent e) {
        int rotation = e.getWheelRotation();
        if (rotation != 0) {
            carousel.move(rotation > 0 ? 1 : -1);
        }
    }
}
