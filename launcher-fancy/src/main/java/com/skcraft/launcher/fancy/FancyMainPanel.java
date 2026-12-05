package com.skcraft.launcher.fancy;

import com.skcraft.launcher.FancyBackgroundPanel;
import com.skcraft.launcher.Instance;
import com.skcraft.launcher.Launcher;
import com.skcraft.launcher.fancy.steam.SteamToggleController;
import com.skcraft.launcher.swing.InstanceTableModel;

import javax.swing.AbstractAction;
import javax.swing.JComponent;
import javax.swing.KeyStroke;
import java.awt.Component;
import java.awt.Point;
import java.awt.event.ActionEvent;
import java.awt.event.KeyEvent;
import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

/**
 * The Fancy main window content: the pack card carousel on top, the news box below and the action bar at the
 * bottom, over the Fancy background. Sizes follow the window height (see {@link UiScale}).
 */
public final class FancyMainPanel extends FancyBackgroundPanel {

    private final CardCarousel carousel;
    private final NewsBox news;
    private final ActionBar bar;
    private final WindowIconButton fullscreenButton;
    private final WindowIconButton closeButton;
    private final FancyActions actions;
    private boolean fullscreen;
    private double appliedScale = -1;

    /**
     * Creates the panel and starts loading the news.
     *
     * @param launcher the launcher
     * @param model the same table model the Classic window uses; the carousel follows its changes
     * @param actions what to do when the user launches, opens a menu, etc.
     */
    public FancyMainPanel(Launcher launcher, InstanceTableModel model, FancyActions actions) {
        this.actions = actions;
        setLayout(null);
        setFocusable(true);
        carousel = new CardCarousel(launcher.getInstances(), model, new CarouselListener() {
            @Override
            public void launchRequested(Instance instance) {
                FancyMainPanel.this.actions.launch(instance);
            }

            @Override
            public void menuRequested(Component component, int x, int y, Instance instance) {
                FancyMainPanel.this.actions.showMenu(component, x, y, instance);
            }

            @Override
            public void selectionChanged(String instanceName) {
                FancyMainPanel.this.actions.selectedPackChanged(instanceName);
            }
        });
        carousel.setCardArt(new CardImageCache(CardArt.constant(getBackgroundImage()), new HttpCardFetcher(),
                cardLoader(), carousel::repaint));
        news = new NewsBox(launcher);
        bar = new ActionBar(actions::refresh, actions::showOptions, this::launchSelected, actions::selfUpdate,
                actions::downloadUpdatesChanged);
        SteamToggleController steamController = new SteamToggleController(
                this, launcher, getBackgroundImage(), new SteamToggleController.ToggleView() {
                    @Override
                    public void configure(boolean visible, boolean selected, boolean enabled, String tooltip) {
                        bar.configureSteamToggle(visible, selected, enabled, tooltip);
                    }

                    @Override
                    public void setSelected(boolean selected) {
                        bar.setSteamToggleSelected(selected);
                    }

                    @Override
                    public void setEnabled(boolean enabled) {
                        bar.setSteamToggleEnabled(enabled);
                    }
                });
        bar.setSteamToggleHandler(steamController::onToggled);
        fullscreenButton = new WindowIconButton(WindowIconButton.Icon.ENTER_FULLSCREEN, "Fullscreen (F11)");
        closeButton = new WindowIconButton(WindowIconButton.Icon.CLOSE, "Close");
        closeButton.setVisible(false);
        fullscreenButton.addActionListener(e -> actions.toggleFullscreen());
        closeButton.addActionListener(e -> actions.closeWindow());
        // Add corner controls first so they stay above the carousel in Swing Z-order.
        add(closeButton);
        add(fullscreenButton);
        add(carousel);
        add(news);
        add(bar);
        installKeys();
        news.reload();
        steamController.start();
    }

    /** One daemon thread for downloading card pictures, so the Swing thread never waits on the network. */
    private static Executor cardLoader() {
        return Executors.newSingleThreadExecutor(runnable -> {
            Thread thread = new Thread(runnable, "card-images");
            thread.setDaemon(true);
            return thread;
        });
    }

    /** Sets where the card pictures come from (per-pack pictures plug in here). */
    public void setCardArt(CardArt art) {
        carousel.setCardArt(art);
    }

    /** Whether "Download modpack updates" is ticked. */
    public boolean isUpdatePermitted() {
        return bar.isUpdatePermitted();
    }

    /** Sets the "Download modpack updates" toggle state. */
    public void setUpdatePermitted(boolean permitted) {
        bar.setUpdatePermitted(permitted);
    }

    /** Restores a remembered pack selection by instance name. */
    public void selectPack(String instanceName) {
        carousel.selectByName(instanceName);
    }

    /** Updates the top-right window controls for windowed vs borderless fullscreen mode. */
    public void setFullscreen(boolean fullscreen) {
        this.fullscreen = fullscreen;
        if (fullscreen) {
            fullscreenButton.setIconState(WindowIconButton.Icon.EXIT_FULLSCREEN, "Exit fullscreen (F11)");
        } else {
            fullscreenButton.setIconState(WindowIconButton.Icon.ENTER_FULLSCREEN, "Fullscreen (F11)");
        }
        closeButton.setVisible(fullscreen);
        revalidate();
        repaint();
    }

    /** Shows or hides the Update launcher button. */
    public void setSelfUpdateVisible(boolean visible) {
        bar.setSelfUpdateVisible(visible);
    }

    /** Reloads the news box. */
    public void reloadNews() {
        news.reload();
    }

    private void launchSelected() {
        Instance selected = carousel.getSelectedInstance();
        if (selected != null) {
            actions.launch(selected);
        }
    }

    /** Opens the pack menu for the selected card (keyboard and controller route). */
    private void showSelectedMenu() {
        Point anchor = carousel.getSelectedCardAnchor();
        actions.showMenu(carousel, anchor.x, anchor.y, carousel.getSelectedInstance());
    }

    private void installKeys() {
        bind("LEFT", () -> carousel.move(-1));
        bind("RIGHT", () -> carousel.move(1));
        bind("ENTER", this::launchSelected);
        bind("PAGE_UP", () -> news.scrollPage(-1));
        bind("PAGE_DOWN", () -> news.scrollPage(1));
        bind("shift F10", this::showSelectedMenu);
        bind("F5", actions::refresh);
        bind("F2", actions::showOptions);
        bind("F11", actions::toggleFullscreen);
    }

    private void bind(String key, final Runnable action) {
        getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke(key), key);
        getActionMap().put(key, new AbstractAction() {
            @Override
            public void actionPerformed(ActionEvent e) {
                action.run();
            }
        });
    }

    @Override
    public void doLayout() {
        MainGeometry geometry = MainGeometry.compute(getWidth(), getHeight(), fullscreen);
        double scale = UiScale.forSize(getWidth(), getHeight());
        if (scale != appliedScale) {
            appliedScale = scale;
            news.applyScale(scale);
            bar.applyScale(scale);
        }
        fullscreenButton.setBounds(geometry.fullscreenButton);
        closeButton.setBounds(geometry.closeButton);
        carousel.setBounds(geometry.carousel);
        news.setBounds(geometry.news);
        bar.setBounds(geometry.bar);
    }
}
