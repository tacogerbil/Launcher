package com.skcraft.launcher.fancy;

import com.skcraft.launcher.Instance;
import com.skcraft.launcher.InstanceList;

import javax.swing.JPanel;
import javax.swing.event.TableModelListener;
import javax.swing.table.TableModel;
import java.awt.Color;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Point;
import java.util.List;

/**
 * The horizontal row of pack cards. Shows one card per instance from the launcher's instance list and follows the
 * same table model the Classic window uses, so it refreshes whenever the list changes.
 */
final class CardCarousel extends JPanel {

    private final InstanceList instances;
    private final CarouselListener listener;
    private final CardPainter painter = new CardPainter();
    private final ArrowButton previous = new ArrowButton(ArrowButton.Direction.LEFT, "Previous");
    private final ArrowButton next = new ArrowButton(ArrowButton.Direction.RIGHT, "Next");
    private CardArt art = CardArt.constant(null);
    private int selected;
    private String selectedName;

    CardCarousel(InstanceList instances, TableModel model, CarouselListener listener) {
        this.instances = instances;
        this.listener = listener;
        setOpaque(false);
        setLayout(null);
        add(previous);
        add(next);
        previous.addActionListener(e -> move(-1));
        next.addActionListener(e -> move(1));
        model.addTableModelListener(modelListener());
        CarouselMouse mouse = new CarouselMouse(this, listener);
        addMouseListener(mouse);
        addMouseMotionListener(mouse);
        addMouseWheelListener(mouse);
        updateArrows();
    }

    private TableModelListener modelListener() {
        return e -> {
            if (instances.size() > 0) {
                selected = indexOfName(selectedName);
                rememberSelection();
            } else {
                selected = 0;
            }
            updateArrows();
            repaint();
        };
    }

    /** Restores a remembered pack by instance name (now if loaded, or when the model next populates). */
    void selectByName(String name) {
        selectedName = name;
        if (instances.size() > 0) {
            selected = indexOfName(name);
            rememberSelection();
            updateArrows();
            repaint();
        }
    }

    private int indexOfName(String wanted) {
        if (wanted != null) {
            for (int i = 0; i < instances.size(); i++) {
                if (wanted.equals(instances.get(i).getName())) {
                    return i;
                }
            }
        }
        return 0;
    }

    private void rememberSelection() {
        Instance current = getSelectedInstance();
        selectedName = current == null ? null : current.getName();
    }

    /** Sets where the card pictures come from. */
    void setCardArt(CardArt art) {
        this.art = art;
        repaint();
    }

    /** The selected pack, or null if there are none. */
    Instance getSelectedInstance() {
        return selected >= 0 && selected < instances.size() ? instances.get(selected) : null;
    }

    /** Where to anchor a popup menu for the selected card: its centre, or the carousel's centre if there is none. */
    Point getSelectedCardAnchor() {
        for (CarouselGeometry.Slot slot : slots()) {
            if (slot.isSelected()) {
                return new Point((int) slot.getBounds().getCenterX(), (int) slot.getBounds().getCenterY());
            }
        }
        return new Point(getWidth() / 2, getHeight() / 2);
    }

    /** Moves the selection by a number of cards, stopping at the ends. */
    void move(int delta) {
        select(selected + delta);
    }

    /** Selects a card by index (clamped). */
    void select(int index) {
        int clamped = Math.max(0, Math.min(instances.size() - 1, index));
        if (clamped != selected) {
            selected = clamped;
            rememberSelection();
            updateArrows();
            repaint();
            if (selectedName != null) {
                listener.selectionChanged(selectedName);
            }
        }
    }

    /** The slots currently on screen. */
    List<CarouselGeometry.Slot> slots() {
        return CarouselGeometry.layout(getWidth(), getHeight(), instances.size(), selected);
    }

    /** The index of the card at a point, or -1. */
    int getIndexAt(int x, int y) {
        return CarouselGeometry.indexAt(slots(), x, y);
    }

    private void updateArrows() {
        previous.setEnabled(selected > 0);
        next.setEnabled(selected < instances.size() - 1);
    }

    @Override
    public void doLayout() {
        int side = Math.max(28, Math.min(getHeight() / 5, 72));
        previous.setSide(side);
        next.setSide(side);
        int y = (getHeight() - side) / 2;
        int edge = Math.max(8, side / 3);
        previous.setBounds(edge, y, side, side);
        next.setBounds(getWidth() - side - edge, y, side, side);
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = Glass.smooth(g);
        if (instances.size() == 0) {
            paintEmpty(g2);
        }
        for (CarouselGeometry.Slot slot : slots()) {
            Instance instance = instances.get(slot.getIndex());
            painter.paint(g2, slot.getBounds(), instance.getTitle(), CardStatus.of(instance),
                    art.imageFor(instance), slot.isSelected());
        }
        g2.dispose();
    }

    private void paintEmpty(Graphics2D g2) {
        g2.setFont(Glass.font(java.awt.Font.BOLD, Math.max(16f, getHeight() / 12f)));
        FontMetrics fm = g2.getFontMetrics();
        String text = FancyText.tr("fancy.noPacks", "No modpacks found");
        g2.setColor(new Color(255, 255, 255, 170));
        g2.drawString(text, (getWidth() - fm.stringWidth(text)) / 2, getHeight() / 2);
    }
}
