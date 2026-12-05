package com.skcraft.launcher.fancy;

import javax.swing.BorderFactory;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.awt.Graphics;
import java.util.function.Consumer;

/**
 * The bottom bar: Check for updates, the Download modpack updates toggle, (Update launcher when one exists),
 * Options and Launch.
 */
final class ActionBar extends JPanel {

    private final PillButton refresh = new PillButton(FancyText.tr("launcher.checkForUpdates", "Check for updates"), false);
    private final PillToggle updates = new PillToggle(FancyText.tr("launcher.downloadUpdates", "Download modpack updates"));
    private final PillToggle addToSteam = new PillToggle(FancyText.tr("launcher.addToSteam", "Add to Steam"));
    private final PillButton selfUpdate = new PillButton(FancyText.tr("launcher.updateLauncher", "Update launcher..."), false);
    private final PillButton options = new PillButton(FancyText.tr("launcher.options", "Options..."), false);
    private final PillButton launch = new PillButton(FancyText.tr("launcher.launch", "Launch"), true);
    private final FlowLayout leftLayout = new FlowLayout(FlowLayout.LEFT, 10, 0);
    private final FlowLayout rightLayout = new FlowLayout(FlowLayout.RIGHT, 10, 0);
    private Consumer<Boolean> onSteamToggled;
    private int arc = 30;

    ActionBar(Runnable onRefresh, Runnable onOptions, Runnable onLaunch, Runnable onSelfUpdate,
            Consumer<Boolean> onUpdatesToggled) {
        super(new BorderLayout());
        setOpaque(false);
        selfUpdate.setVisible(false);
        addToSteam.setSelected(false);
        addToSteam.setVisible(false);
        refresh.addActionListener(e -> onRefresh.run());
        updates.addActionListener(e -> onUpdatesToggled.accept(updates.isSelected()));
        addToSteam.addActionListener(e -> {
            if (onSteamToggled != null) {
                onSteamToggled.accept(addToSteam.isSelected());
            }
        });
        options.addActionListener(e -> onOptions.run());
        launch.addActionListener(e -> onLaunch.run());
        selfUpdate.addActionListener(e -> onSelfUpdate.run());
        JPanel left = group(leftLayout, refresh, updates, addToSteam);
        JPanel right = group(rightLayout, selfUpdate, options, launch);
        add(left, BorderLayout.WEST);
        add(right, BorderLayout.EAST);
        applyScale(1.0);
    }

    private static JPanel group(FlowLayout layout, java.awt.Component... parts) {
        JPanel panel = new JPanel(layout);
        panel.setOpaque(false);
        for (java.awt.Component part : parts) {
            panel.add(part);
        }
        // A GridBagLayout wrapper centres the row vertically in the bar.
        JPanel centred = new JPanel(new java.awt.GridBagLayout());
        centred.setOpaque(false);
        centred.add(panel);
        return centred;
    }

    /** Whether "Download modpack updates" is ticked. */
    boolean isUpdatePermitted() {
        return updates.isSelected();
    }

    /** Sets the "Download modpack updates" toggle without firing a user-change event. */
    void setUpdatePermitted(boolean permitted) {
        updates.setSelected(permitted);
    }

    /** Shows or hides the Update launcher button (shown only when an update exists). */
    void setSelfUpdateVisible(boolean visible) {
        selfUpdate.setVisible(visible);
        revalidate();
        repaint();
    }

    /** Registers the handler invoked when the user clicks "Add to Steam". */
    void setSteamToggleHandler(Consumer<Boolean> handler) {
        this.onSteamToggled = handler;
    }

    /** Configures visibility, selection, enabled state, and tooltip of the "Add to Steam" toggle. */
    void configureSteamToggle(boolean visible, boolean selected, boolean enabled, String tooltip) {
        addToSteam.setSelected(selected);
        addToSteam.setEnabled(enabled);
        addToSteam.setToolTipText(tooltip);
        addToSteam.setVisible(visible);
        revalidate();
        repaint();
    }

    /** Sets the "Add to Steam" toggle selection without firing a user-change event. */
    void setSteamToggleSelected(boolean selected) {
        addToSteam.setSelected(selected);
        repaint();
    }

    /** Enables or disables the "Add to Steam" toggle. */
    void setSteamToggleEnabled(boolean enabled) {
        addToSteam.setEnabled(enabled);
        repaint();
    }

    /** Resizes the buttons and spacing for the given UI scale. */
    void applyScale(double scale) {
        int gap = UiScale.px(10, scale);
        leftLayout.setHgap(gap);
        rightLayout.setHgap(gap);
        setBorder(BorderFactory.createEmptyBorder(UiScale.px(4, scale), UiScale.px(10, scale),
                UiScale.px(4, scale), UiScale.px(10, scale)));
        refresh.applyScale(scale);
        updates.applyScale(scale);
        addToSteam.applyScale(scale);
        selfUpdate.applyScale(scale);
        options.applyScale(scale);
        launch.applyScale(scale);
        arc = UiScale.px(60, scale);
        revalidate();
    }

    @Override
    protected void paintComponent(Graphics g) {
        Glass.paintPanel(g, getWidth(), getHeight(), arc);
    }
}
