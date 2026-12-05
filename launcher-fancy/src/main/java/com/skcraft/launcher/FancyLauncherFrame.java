/*
 * SKCraft Launcher
 * Copyright (C) 2010-2014 Albert Pham <http://www.sk89q.com> and contributors
 * Please see LICENSE.txt for license information.
 */

package com.skcraft.launcher;

import com.skcraft.launcher.dialog.LauncherFrame;
import com.skcraft.launcher.fancy.FancyActions;
import com.skcraft.launcher.fancy.FancyMainPanel;
import com.skcraft.launcher.fancy.FancySettings;
import com.skcraft.launcher.fancy.FancySettingsStore;
import com.skcraft.launcher.fancy.WindowPlacement;
import com.skcraft.launcher.fancy.gamepad.GamepadService;
import lombok.NonNull;

import javax.swing.JFrame;
import javax.swing.JRootPane;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Frame;
import java.awt.GraphicsConfiguration;
import java.awt.GraphicsDevice;
import java.awt.GraphicsEnvironment;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.Toolkit;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * The Fancy main window: a card carousel, a news box and an action bar. All behaviour (launching, the popup menu,
 * options, refresh) is the Classic window's own, reached through the protected methods of {@link LauncherFrame}.
 */
public class FancyLauncherFrame extends LauncherFrame {

    private static final Dimension MINIMUM = new Dimension(1024, 640);
    private static final Dimension PREFERRED = new Dimension(1280, 800);

    // Assigned by initComponents(), which the superclass constructor calls: no initialiser here on purpose.
    private FancyMainPanel mainPanel;
    private GamepadService gamepad;
    private File settingsFile;
    private FancySettings settings;
    private boolean fullscreen;
    private Rectangle lastWindowedBounds;

    /**
     * Create a new frame.
     *
     * @param launcher the launcher
     */
    public FancyLauncherFrame(@NonNull Launcher launcher) {
        super(launcher);
        installWindowListeners();
        applyInitialPlacement();
    }

    @Override
    protected void initComponents() {
        settingsFile = FancySettingsStore.fileIn(getLauncher().getBaseDir());
        settings = FancySettingsStore.load(settingsFile);
        mainPanel = new FancyMainPanel(getLauncher(), getInstancesModel(), new WindowActions());
        mainPanel.setUpdatePermitted(settings.isDownloadUpdates());
        mainPanel.selectPack(settings.getSelectedPack());
        add(mainPanel, BorderLayout.CENTER);
        mainPanel.setSelfUpdateVisible(getLauncher().getUpdateManager().getPendingUpdate());
        getLauncher().getUpdateManager().addPropertyChangeListener(evt -> {
            if ("pendingUpdate".equals(evt.getPropertyName())) {
                mainPanel.setSelfUpdateVisible((Boolean) evt.getNewValue());
            }
        });
        gamepad = GamepadService.start();
    }

    @Override
    public void dispose() {
        saveWindowedBounds();
        if (gamepad != null) {
            gamepad.stop();
            gamepad = null;
        }
        super.dispose();
    }

    @Override
    protected void refreshNews() {
        mainPanel.reloadNews();
    }

    @Override
    protected boolean isUpdatePermitted() {
        return mainPanel.isUpdatePermitted();
    }

    private void installWindowListeners() {
        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentMoved(ComponentEvent e) {
                trackWindowedBounds();
            }

            @Override
            public void componentResized(ComponentEvent e) {
                trackWindowedBounds();
            }
        });
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                saveWindowedBounds();
            }
        });
    }

    private void applyInitialPlacement() {
        GraphicsConfiguration gc = activeGraphicsConfiguration();
        lastWindowedBounds = resolveWindowedBounds(gc);
        boolean startFullscreen = WindowPlacement.resolveFullscreen(settings.getFullscreen(), gc.getBounds());
        if (startFullscreen) {
            applyFullscreen(true);
        } else {
            setMinimumSize(MINIMUM);
            setBounds(lastWindowedBounds);
            mainPanel.setFullscreen(false);
        }
    }

    private void toggleFullscreen() {
        if (!fullscreen) {
            captureCurrentWindowedBounds();
            settings.setWindowBounds(lastWindowedBounds);
        }
        boolean next = !fullscreen;
        settings.setFullscreen(next);
        FancySettingsStore.saveQuietly(settingsFile, settings);
        applyFullscreen(next);
    }

    private void applyFullscreen(boolean enable) {
        fullscreen = enable;
        if (enable) {
            GraphicsConfiguration gc = activeGraphicsConfiguration();
            setExtendedState(JFrame.NORMAL);
            setMinimumSize(null);
            getRootPane().setWindowDecorationStyle(JRootPane.NONE);
            setBounds(gc.getBounds());
        } else {
            setMinimumSize(MINIMUM);
            getRootPane().setWindowDecorationStyle(JRootPane.FRAME);
            setBounds(resolveWindowedBounds(activeGraphicsConfiguration()));
        }
        mainPanel.setFullscreen(enable);
        getRootPane().revalidate();
        getRootPane().repaint();
    }

    private void trackWindowedBounds() {
        if (!fullscreen && isShowing() && (getExtendedState() & Frame.MAXIMIZED_BOTH) == 0) {
            lastWindowedBounds = getBounds();
        }
    }

    private void captureCurrentWindowedBounds() {
        if ((getExtendedState() & Frame.MAXIMIZED_BOTH) == 0 && getWidth() > 0 && getHeight() > 0) {
            lastWindowedBounds = getBounds();
        }
    }

    private void saveWindowedBounds() {
        if (settings == null || settingsFile == null || fullscreen) {
            return;
        }
        captureCurrentWindowedBounds();
        if (lastWindowedBounds != null) {
            settings.setWindowBounds(lastWindowedBounds);
            FancySettingsStore.saveQuietly(settingsFile, settings);
        }
    }

    private Rectangle resolveWindowedBounds(GraphicsConfiguration gc) {
        List<Rectangle> screens = allScreenBounds();
        if (WindowPlacement.isOnAnyScreen(lastWindowedBounds, screens)) {
            return new Rectangle(lastWindowedBounds);
        }
        Rectangle saved = settings.getWindowBounds();
        if (WindowPlacement.isOnAnyScreen(saved, screens)) {
            return saved;
        }
        return WindowPlacement.defaultCentredBounds(usableBounds(gc), MINIMUM, PREFERRED);
    }

    private GraphicsConfiguration activeGraphicsConfiguration() {
        GraphicsConfiguration gc = getGraphicsConfiguration();
        if (gc != null) {
            return gc;
        }
        return GraphicsEnvironment.getLocalGraphicsEnvironment()
                .getDefaultScreenDevice().getDefaultConfiguration();
    }

    private static List<Rectangle> allScreenBounds() {
        GraphicsDevice[] devices = GraphicsEnvironment.getLocalGraphicsEnvironment().getScreenDevices();
        List<Rectangle> result = new ArrayList<>(devices.length);
        for (GraphicsDevice device : devices) {
            result.add(device.getDefaultConfiguration().getBounds());
        }
        return result;
    }

    private static Rectangle usableBounds(GraphicsConfiguration gc) {
        Rectangle bounds = gc.getBounds();
        Insets insets = Toolkit.getDefaultToolkit().getScreenInsets(gc);
        return new Rectangle(
                bounds.x + insets.left,
                bounds.y + insets.top,
                Math.max(0, bounds.width - insets.left - insets.right),
                Math.max(0, bounds.height - insets.top - insets.bottom));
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

        @Override
        public void toggleFullscreen() {
            FancyLauncherFrame.this.toggleFullscreen();
        }

        @Override
        public void closeWindow() {
            dispatchEvent(new WindowEvent(FancyLauncherFrame.this, WindowEvent.WINDOW_CLOSING));
        }

        @Override
        public void downloadUpdatesChanged(boolean enabled) {
            settings.setDownloadUpdates(enabled);
            FancySettingsStore.saveQuietly(settingsFile, settings);
        }

        @Override
        public void selectedPackChanged(String instanceName) {
            settings.setSelectedPack(instanceName);
            FancySettingsStore.saveQuietly(settingsFile, settings);
        }
    }

}
