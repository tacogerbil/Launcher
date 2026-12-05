package com.skcraft.launcher.fancy.steam;

import com.skcraft.launcher.Launcher;
import com.skcraft.launcher.fancy.steam.SteamIntegration.ProbeResult;
import com.skcraft.launcher.fancy.steam.SteamIntegration.SteamContext;
import com.skcraft.launcher.fancy.steam.SteamIntegration.ToggleState;

import javax.imageio.ImageIO;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;
import java.awt.Component;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.InputStream;
import java.lang.reflect.InvocationTargetException;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * Thin Swing controller connecting the ActionBar's "Add to Steam" toggle to {@link SteamIntegration}.
 * Runs filesystem/process work off the EDT and marshals dialogs and toggle updates back onto the EDT.
 */
public final class SteamToggleController {

    private static final Logger log = Logger.getLogger(SteamToggleController.class.getName());
    private static final String DIALOG_TITLE = "Add to Steam";
    private static final String FORCE_CLOSE_PROMPT = "Steam didn't close. Force it closed?";

    private final Component dialogParent;
    private final Launcher launcher;
    private final Image backgroundImage;
    private final ToggleView view;
    private final SteamIntegration integration;
    private final ExecutorService worker;

    private volatile SteamContext activeContext;

    /** Minimal UI surface the controller drives on the EDT. */
    public interface ToggleView {
        void configure(boolean visible, boolean selected, boolean enabled, String tooltip);
        void setSelected(boolean selected);
        void setEnabled(boolean enabled);
    }

    public SteamToggleController(Component dialogParent, Launcher launcher, Image backgroundImage, ToggleView view) {
        this.dialogParent = dialogParent;
        this.launcher = launcher;
        this.backgroundImage = backgroundImage;
        this.view = view;
        this.integration = new SteamIntegration(new SteamProcess.SystemSteamProcess());
        this.worker = Executors.newSingleThreadExecutor(r -> {
            Thread t = new Thread(r, "steam-shortcut");
            t.setDaemon(true);
            return t;
        });
    }

    /** Probes Steam availability in the background and updates the toggle on the EDT. */
    public void start() {
        worker.submit(this::probeInBackground);
    }

    /** Called on the EDT when the user clicks the "Add to Steam" toggle. */
    public void onToggled(boolean desired) {
        SteamContext ctx = activeContext;
        if (ctx == null) {
            view.setSelected(false);
            return;
        }
        view.setEnabled(false);
        worker.submit(() -> applyToggleInBackground(ctx, desired));
    }

    private void probeInBackground() {
        try {
            Path baseDir = launcher.getBaseDir() != null ? launcher.getBaseDir().toPath().toAbsolutePath() : null;
            Path userDir = Paths.get(System.getProperty("user.dir", ".")).toAbsolutePath();
            Path homeDir = Paths.get(System.getProperty("user.home", ""));
            ProbeResult result = integration.probe(
                    baseDir, userDir, System.getProperty("os.name"), System.getenv(), homeDir);
            activeContext = result.context;
            SwingUtilities.invokeLater(() -> applyProbeResult(result.state));
        } catch (Throwable t) {
            log.log(Level.WARNING, "Failed to probe Steam integration", t);
            SwingUtilities.invokeLater(() -> view.configure(false, false, false, null));
        }
    }

    private void applyProbeResult(ToggleState state) {
        switch (state) {
            case LAUNCHED_FROM_STEAM:
                view.configure(true, true, false, "Launched from Steam");
                break;
            case AVAILABLE_ADDED:
                view.configure(true, true, true, null);
                break;
            case AVAILABLE_NOT_ADDED:
                view.configure(true, false, true, null);
                break;
            default:
                view.configure(false, false, false, null);
                break;
        }
    }

    private void applyToggleInBackground(SteamContext ctx, boolean desired) {
        try {
            boolean applied = desired
                    ? integration.addToSteam(ctx, launcherTitle(), loadIcon(), toBuffered(backgroundImage),
                            () -> confirmOnEdt("Steam needs to restart to add the launcher. Restart Steam now?"),
                            () -> confirmOnEdt(FORCE_CLOSE_PROMPT))
                    : integration.removeFromSteam(ctx,
                            () -> confirmOnEdt("Steam needs to restart to remove the launcher. Restart Steam now?"),
                            () -> confirmOnEdt(FORCE_CLOSE_PROMPT));
            boolean finalState = applied ? desired : !desired;
            SwingUtilities.invokeLater(() -> {
                view.setSelected(finalState);
                view.setEnabled(true);
            });
        } catch (Throwable t) {
            log.log(Level.WARNING, "Steam shortcut update failed", t);
            String reason = t.getMessage() != null && !t.getMessage().isEmpty()
                    ? t.getMessage()
                    : t.getClass().getSimpleName();
            SwingUtilities.invokeLater(() -> {
                view.setSelected(false);
                view.setEnabled(true);
                JOptionPane.showMessageDialog(dialogParent,
                        "Could not update Steam shortcut: " + reason,
                        DIALOG_TITLE,
                        JOptionPane.ERROR_MESSAGE);
            });
        }
    }

    private boolean confirmOnEdt(String message) {
        AtomicBoolean confirmed = new AtomicBoolean(false);
        Runnable prompt = () -> {
            int choice = JOptionPane.showConfirmDialog(
                    dialogParent, message, DIALOG_TITLE, JOptionPane.YES_NO_OPTION, JOptionPane.QUESTION_MESSAGE);
            confirmed.set(choice == JOptionPane.YES_OPTION);
        };
        if (SwingUtilities.isEventDispatchThread()) {
            prompt.run();
        } else {
            try {
                SwingUtilities.invokeAndWait(prompt);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return false;
            } catch (InvocationTargetException e) {
                return false;
            }
        }
        return confirmed.get();
    }

    private String launcherTitle() {
        String title = launcher.getTitle();
        return title != null && !title.trim().isEmpty() ? title.trim() : "Launcher";
    }

    private static BufferedImage loadIcon() {
        try (InputStream in = Launcher.class.getResourceAsStream("icon.png")) {
            return in != null ? ImageIO.read(in) : null;
        } catch (IOException | RuntimeException e) {
            return null;
        }
    }

    private static BufferedImage toBuffered(Image image) {
        if (image == null) {
            return null;
        }
        if (image instanceof BufferedImage) {
            return (BufferedImage) image;
        }
        int w = image.getWidth(null);
        int h = image.getHeight(null);
        if (w <= 0 || h <= 0) {
            return null;
        }
        BufferedImage copy = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = copy.createGraphics();
        g.drawImage(image, 0, 0, null);
        g.dispose();
        return copy;
    }
}
