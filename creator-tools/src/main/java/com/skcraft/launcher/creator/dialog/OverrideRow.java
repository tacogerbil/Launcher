package com.skcraft.launcher.creator.dialog;

import com.skcraft.launcher.creator.branding.BrandingSettings;
import com.skcraft.launcher.creator.branding.ProfileStore;
import com.skcraft.launcher.swing.SwingHelper;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;

/** One line in the Launcher Settings dialog: a preview of an image override, a status label and a Choose... button. */
class OverrideRow {

    private static final int PREVIEW = 48;
    private static final Color CUSTOM_COLOUR = new Color(0x2E7D32);

    private final String resourceName;
    private final ProfileStore store;
    private final BrandingSettings settings;
    private final JLabel preview = new JLabel("(default)", SwingConstants.CENTER);
    private final JLabel status = new JLabel("Default");
    private final JButton choose = new JButton("Choose...");

    OverrideRow(final Component owner, String resourceName, ProfileStore store, BrandingSettings settings) {
        this.resourceName = resourceName;
        this.store = store;
        this.settings = settings;
        preview.setPreferredSize(new Dimension(PREVIEW, PREVIEW));
        refresh();
        choose.addActionListener(e -> pick(owner));
    }

    String getResourceName() {
        return resourceName;
    }

    JLabel getPreview() {
        return preview;
    }

    JLabel getStatus() {
        return status;
    }

    JButton getChoose() {
        return choose;
    }

    /**
     * Picks the folder the file chooser opens in: the remembered one if it still exists, otherwise the given home
     * folder.
     */
    static File startFolder(String remembered, File home) {
        if (remembered != null && !remembered.trim().isEmpty()) {
            File dir = new File(remembered.trim());
            if (dir.isDirectory()) {
                return dir;
            }
        }
        return home;
    }

    /** Greys the row out (or back in) when the chosen launcher style does not use this image. */
    void setSlotEnabled(boolean enabled) {
        choose.setEnabled(enabled);
        preview.setEnabled(enabled);
        status.setEnabled(enabled);
        choose.setToolTipText(enabled ? null : "The chosen launcher style does not use this image");
    }

    private void pick(Component owner) {
        File home = new File(System.getProperty("user.home"));
        JFileChooser chooser = new JFileChooser(startFolder(settings.getLastImageDir(), home));
        chooser.setDialogTitle("Choose a replacement for " + resourceName);
        if (chooser.showOpenDialog(owner) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File picked = chooser.getSelectedFile();
        try {
            store.setOverride(resourceName, picked);
            settings.setLastImageDir(picked.getAbsoluteFile().getParent());
            refresh();
        } catch (IOException e) {
            SwingHelper.showErrorDialog(owner, "Could not copy the file: " + e.getMessage(), "Error", e);
        }
    }

    private void refresh() {
        File file = new File(store.overridesDir(), resourceName);
        preview.setToolTipText(file.getAbsolutePath());
        status.setToolTipText(file.getAbsolutePath());
        preview.setIcon(null);
        preview.setText("(default)");
        showStatus("Default", false);
        if (!file.isFile()) {
            return;
        }
        try {
            BufferedImage image = ImageIO.read(file);
            if (image != null) {
                preview.setText(null);
                preview.setIcon(new ImageIcon(image.getScaledInstance(PREVIEW, PREVIEW, Image.SCALE_SMOOTH)));
                showStatus("Custom image set", true);
            } else {
                preview.setText("(custom)");
                showStatus("Custom file set, not an image", true);
            }
        } catch (IOException e) {
            preview.setText("(unreadable)");
            showStatus("Custom image set, but unreadable", true);
        }
    }

    private void showStatus(String text, boolean custom) {
        status.setText(text);
        status.setFont(status.getFont().deriveFont(custom ? Font.BOLD : Font.PLAIN));
        status.setForeground(custom ? CUSTOM_COLOUR : null);
    }
}
