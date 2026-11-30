package com.skcraft.launcher.creator.controller;

import com.skcraft.launcher.creator.importer.ServerSetupRequest;

import javax.swing.*;
import java.awt.*;
import java.io.File;
import java.util.prefs.Preferences;

/**
 * The server-related options of the "Import options" dialog: download, set up, folder, EULA. With the download box
 * unticked (or no official server pack) setting up builds the server from the modpack.
 */
class ServerOptionsPanel extends JPanel {

    private static final String PARENT_KEY = "serverSetupParent";

    private final Preferences prefs = Preferences.userNodeForPackage(ServerOptionsPanel.class);
    private final JCheckBox download = new JCheckBox("Also download the official server pack (if there is one)", true);
    private final JCheckBox setup = new JCheckBox("Set up a ready-to-run server (uses the official server pack if there is one, otherwise builds one from the modpack)", false);
    private final JTextField folder = new JTextField(34);
    private final JButton browse = new JButton("Browse...");
    private final JCheckBox eula = new JCheckBox("I accept the Minecraft EULA (aka.ms/MinecraftEULA)", false);

    /**
     * @param slug the pack's folder name, used for the default server folder
     * @param curseForge true for CurseForge packs, the only ones that can have an official server pack
     */
    ServerOptionsPanel(String slug, boolean curseForge) {
        super(new GridBagLayout());
        String parent = prefs.get(PARENT_KEY, new File(System.getProperty("user.home"), "MinecraftServers").getPath());
        folder.setText(new File(parent, slug).getPath());
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.gridwidth = 2;
        c.anchor = GridBagConstraints.WEST;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1;
        download.setVisible(curseForge);
        add(download, c);
        add(setup, c);
        c.gridwidth = 1;
        add(folder, c);
        c.gridx = 1;
        c.weightx = 0;
        add(browse, c);
        c.gridx = 0;
        c.gridwidth = 2;
        add(eula, c);
        setup.addActionListener(e -> refresh());
        browse.addActionListener(e -> browse());
        refresh();
    }

    private void refresh() {
        folder.setEnabled(setup.isSelected());
        browse.setEnabled(setup.isSelected());
        eula.setEnabled(setup.isSelected());
    }

    private void browse() {
        JFileChooser chooser = new JFileChooser(new File(folder.getText()).getParentFile());
        chooser.setDialogTitle("Choose the server folder");
        chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        if (chooser.showDialog(this, "Select") == JFileChooser.APPROVE_OPTION) {
            folder.setText(chooser.getSelectedFile().getPath());
        }
    }

    /** @return true if a server pack should be downloaded */
    boolean isDownload() {
        return download.isSelected();
    }

    /** @return a problem to show the user, or null if the options are fine */
    String validationError() {
        if (setup.isSelected() && folder.getText().trim().isEmpty()) {
            return "Choose a folder for the server, or untick \"Set up a ready-to-run server\".";
        }
        return null;
    }

    /**
     * Call after OK; remembers the chosen parent folder.
     *
     * @return the setup request, or null if setup was not ticked
     */
    ServerSetupRequest request() {
        if (!setup.isSelected()) {
            return null;
        }
        File dir = new File(folder.getText().trim());
        if (dir.getParent() != null) {
            prefs.put(PARENT_KEY, dir.getParent());
        }
        return new ServerSetupRequest(dir, eula.isSelected());
    }
}
