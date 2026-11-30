package com.skcraft.launcher.creator.dialog;

import com.skcraft.launcher.creator.branding.ProfileStore;
import com.skcraft.launcher.swing.SwingHelper;

import javax.imageio.ImageIO;
import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;

/** One line in the Launcher Settings dialog: a preview of an image override and a Choose... button. */
class OverrideRow {

    private static final int PREVIEW = 48;

    private final String resourceName;
    private final ProfileStore store;
    private final JLabel preview = new JLabel("(default)", SwingConstants.CENTER);
    private final JButton choose = new JButton("Choose...");

    OverrideRow(final Component owner, String resourceName, ProfileStore store) {
        this.resourceName = resourceName;
        this.store = store;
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

    JButton getChoose() {
        return choose;
    }

    /** Greys the row out (or back in) when the chosen launcher style does not use this image. */
    void setSlotEnabled(boolean enabled) {
        choose.setEnabled(enabled);
        preview.setEnabled(enabled);
        choose.setToolTipText(enabled ? null : "The chosen launcher style does not use this image");
    }

    private void pick(Component owner) {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Choose a replacement for " + resourceName);
        if (chooser.showOpenDialog(owner) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        try {
            store.setOverride(resourceName, chooser.getSelectedFile());
            refresh();
        } catch (IOException e) {
            SwingHelper.showErrorDialog(owner, "Could not copy the file: " + e.getMessage(), "Error", e);
        }
    }

    private void refresh() {
        File file = new File(store.overridesDir(), resourceName);
        preview.setIcon(null);
        preview.setText("(default)");
        if (!file.isFile()) {
            return;
        }
        try {
            BufferedImage image = ImageIO.read(file);
            if (image != null) {
                preview.setText(null);
                preview.setIcon(new ImageIcon(image.getScaledInstance(PREVIEW, PREVIEW, Image.SCALE_SMOOTH)));
            } else {
                preview.setText("(custom)");
            }
        } catch (IOException e) {
            preview.setText("(unreadable)");
        }
    }
}
