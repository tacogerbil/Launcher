/*
 * SKCraft Launcher
 * Copyright (C) 2010-2014 Albert Pham <http://www.sk89q.com> and contributors
 * Please see LICENSE.txt for license information.
 */

package com.skcraft.launcher;

import com.skcraft.launcher.dialog.LauncherFrame;
import com.skcraft.launcher.fancy.FancyActions;
import com.skcraft.launcher.fancy.FancyMainPanel;
import lombok.NonNull;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.GraphicsEnvironment;
import java.awt.Rectangle;

/**
 * The Fancy main window: a card carousel, a news box and an action bar. All behaviour (launching, the popup menu,
 * options, refresh) is the Classic window's own, reached through the protected methods of {@link LauncherFrame}.
 */
public class FancyLauncherFrame extends LauncherFrame {

    private static final Dimension MINIMUM = new Dimension(1024, 640);
    private static final Dimension PREFERRED = new Dimension(1280, 800);

    // Assigned by initComponents(), which the superclass constructor calls: no initialiser here on purpose.
    private FancyMainPanel mainPanel;

    /**
     * Create a new frame.
     *
     * @param launcher the launcher
     */
    public FancyLauncherFrame(@NonNull Launcher launcher) {
        super(launcher);
        setMinimumSize(MINIMUM);
        setSize(defaultSize());
        setLocationRelativeTo(null);
    }

    @Override
    protected void initComponents() {
        mainPanel = new FancyMainPanel(getLauncher(), getInstancesModel(), new WindowActions());
        add(mainPanel, BorderLayout.CENTER);
        mainPanel.setSelfUpdateVisible(getLauncher().getUpdateManager().getPendingUpdate());
        getLauncher().getUpdateManager().addPropertyChangeListener(evt -> {
            if ("pendingUpdate".equals(evt.getPropertyName())) {
                mainPanel.setSelfUpdateVisible((Boolean) evt.getNewValue());
            }
        });
    }

    @Override
    protected void refreshNews() {
        mainPanel.reloadNews();
    }

    @Override
    protected boolean isUpdatePermitted() {
        return mainPanel.isUpdatePermitted();
    }

    /** 1280x800 where the screen allows, otherwise the usable screen area, never below the minimum size. */
    private static Dimension defaultSize() {
        Rectangle usable = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds();
        int w = Math.max(MINIMUM.width, Math.min(PREFERRED.width, usable.width));
        int h = Math.max(MINIMUM.height, Math.min(PREFERRED.height, usable.height));
        return new Dimension(w, h);
    }

    private class WindowActions implements FancyActions {
        @Override
        public void launch(com.skcraft.launcher.Instance instance) {
            FancyLauncherFrame.this.launch(instance);
        }

        @Override
        public void showMenu(Component component, int x, int y, com.skcraft.launcher.Instance instance) {
            popupInstanceMenu(component, x, y, instance);
        }

        @Override
        public void refresh() {
            FancyLauncherFrame.this.refresh();
        }

        @Override
        public void showOptions() {
            FancyLauncherFrame.this.showOptions();
        }

        @Override
        public void selfUpdate() {
            getLauncher().getUpdateManager().performUpdate(FancyLauncherFrame.this);
        }
    }

}
