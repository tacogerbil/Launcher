package com.skcraft.launcher.creator.dialog;

import com.skcraft.launcher.creator.branding.BrandingProfile;
import com.skcraft.launcher.creator.branding.BrandingSettings;
import com.skcraft.launcher.creator.branding.LauncherStyle;
import com.skcraft.launcher.creator.branding.ProfileStore;
import com.skcraft.launcher.swing.SwingHelper;
import net.miginfocom.swing.MigLayout;

import javax.swing.*;
import java.awt.*;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Form for the per-pack launcher profile, the per-PC settings and the image overrides. Edits the objects it is
 * given when OK is pressed; the caller saves them.
 */
public class LauncherSettingsDialog extends JDialog {

    private final JTextField displayName = new JTextField(28);
    private final JTextField shortName = new JTextField(28);
    private final JTextField playerName = new JTextField(28);
    private final JTextField jarName = new JTextField(28);
    private final JTextField version = new JTextField(28);
    private final JTextField uploadUrl = new JTextField(28);
    private final JTextField siteUrl = new JTextField(28);
    private final JTextField webRoot = new JTextField(28);
    private final JTextField launchersDir = new JTextField(28);
    private final Map<LauncherStyle, JCheckBox> styleBoxes = new LinkedHashMap<>();
    private final JCheckBox packageWindows = new JCheckBox("Java-included package: Windows");
    private final JCheckBox packageLinux = new JCheckBox("Linux / SteamOS");
    private final JComboBox<LauncherStyle> mainStyle = new JComboBox<>();
    private final List<OverrideRow> imageRows = new ArrayList<>();
    private final BrandingProfile profile;
    private final BrandingSettings settings;
    private boolean accepted;

    private LauncherSettingsDialog(Window owner, BrandingProfile profile, BrandingSettings settings,
            ProfileStore store) {
        super(owner, "Launcher Settings", ModalityType.DOCUMENT_MODAL);
        this.profile = profile;
        this.settings = settings;
        setDefaultCloseOperation(DISPOSE_ON_CLOSE);
        JPanel panel = new JPanel(new MigLayout("insets dialog, fillx", "[right][grow,fill][]"));
        addProfileFields(panel);
        addSettingsFields(panel);
        addImages(panel, store);
        panel.add(buttons(), "span, gaptop 12, right");
        setContentPane(new JScrollPane(panel));
        pack();
        setSize(Math.min(getWidth() + 30, 760), Math.min(getHeight() + 10, 760));
        setLocationRelativeTo(owner);
    }

    /** Shows the dialog; returns true if OK was pressed (the profile and settings objects were then updated). */
    public static boolean show(Window owner, BrandingProfile profile, BrandingSettings settings, ProfileStore store) {
        LauncherSettingsDialog dialog = new LauncherSettingsDialog(owner, profile, settings, store);
        dialog.setVisible(true);
        return dialog.accepted;
    }

    private void addProfileFields(JPanel panel) {
        panel.add(new JLabel("<html><b>This modpack's launcher</b>"), "span, wrap");
        addEditionFields(panel);
        row(panel, "Display name", displayName, profile.getDisplayName(), "Shown in window titles");
        row(panel, "Short name", shortName, profile.getShortName(), "Data folder and file names");
        row(panel, "Offline player name", playerName, profile.getOfflinePlayerName(), null);
        row(panel, "Jar file name", jarName, profile.getJarName(), "No spaces; .jar is added");
        row(panel, "Version", version, profile.getVersion(), "Blank = date-based, automatic");
        row(panel, "Upload URL", uploadUrl, profile.getUploadUrl(), "Blank = site URL + _upload path");
    }

    private void addEditionFields(JPanel panel) {
        JPanel boxes = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        for (LauncherStyle s : LauncherStyle.values()) {
            JCheckBox box = new JCheckBox(s.getLabel(), profile.getStyles().contains(s));
            box.addActionListener(e -> editionsChanged());
            styleBoxes.put(s, box);
            boxes.add(box);
        }
        panel.add(new JLabel("Launcher styles"));
        panel.add(boxes, "span 2, wrap");
        panel.add(new JLabel("Main style"));
        panel.add(mainStyle);
        panel.add(new JLabel("Keeps the plain file names; others get a suffix"), "wrap");
        refreshMainChoices(profile.getMainStyle());
        addPackageFields(panel);
    }

    private void addPackageFields(JPanel panel) {
        packageWindows.setSelected(profile.isJavaPackageWindows());
        packageLinux.setSelected(profile.isJavaPackageLinux());
        JPanel boxes = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        boxes.add(packageWindows);
        boxes.add(packageLinux);
        panel.add(new JLabel("Packages"));
        panel.add(boxes, "span 2, wrap");
        panel.add(new JLabel(""));
        panel.add(new JLabel("One zip / tar.gz per style that includes Java, so players install nothing"),
                "span 2, wrap");
    }

    private List<LauncherStyle> checkedStyles() {
        List<LauncherStyle> checked = new ArrayList<>();
        for (Map.Entry<LauncherStyle, JCheckBox> e : styleBoxes.entrySet()) {
            if (e.getValue().isSelected()) {
                checked.add(e.getKey());
            }
        }
        return checked;
    }

    private void refreshMainChoices(LauncherStyle preferred) {
        mainStyle.removeAllItems();
        List<LauncherStyle> checked = checkedStyles();
        for (LauncherStyle s : checked) {
            mainStyle.addItem(s);
        }
        mainStyle.setSelectedItem(checked.contains(preferred) ? preferred : null);
    }

    private void editionsChanged() {
        refreshMainChoices((LauncherStyle) mainStyle.getSelectedItem());
        updateImageRows();
    }

    private void addSettingsFields(JPanel panel) {
        panel.add(new JLabel("<html><b>This PC</b>"), "span, gaptop 12, wrap");
        row(panel, "Site URL", siteUrl, settings.getSiteUrl(), "e.g. https://example.com");
        row(panel, "Web root folder", webRoot, settings.getWebRoot(), "Folder the site serves");
        row(panel, "Launchers folder", launchersDir, settings.getLaunchersDir(), "Blank = <web root>/MC/launchers");
    }

    private void addImages(JPanel panel, ProfileStore store) {
        panel.add(new JLabel("<html><b>Images</b> (copied into the pack's overrides folder)"),
                "span, gaptop 12, wrap");
        for (String image : LauncherStyle.allImageSlots()) {
            OverrideRow row = new OverrideRow(this, image, store, settings);
            imageRows.add(row);
            JPanel thumb = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
            thumb.add(row.getPreview());
            thumb.add(row.getStatus());
            panel.add(new JLabel(image));
            panel.add(thumb);
            panel.add(row.getChoose(), "wrap");
        }
        updateImageRows();
        JButton open = new JButton("Open overrides folder");
        open.addActionListener(e -> {
            store.overridesDir().mkdirs();
            SwingHelper.browseDir(store.overridesDir(), this);
        });
        panel.add(open, "span, wrap");
        panel.add(new JLabel("Other files (e.g. login.html) can be dropped in that folder by hand."), "span, wrap");
    }

    private void updateImageRows() {
        List<LauncherStyle> checked = checkedStyles();
        for (OverrideRow row : imageRows) {
            boolean used = false;
            for (LauncherStyle s : checked) {
                used |= s.supportsImage(row.getResourceName());
            }
            row.setSlotEnabled(used);
        }
    }

    private JPanel buttons() {
        JPanel bar = new JPanel(new FlowLayout(FlowLayout.RIGHT));
        JButton ok = new JButton("Save");
        JButton cancel = new JButton("Cancel");
        ok.addActionListener(e -> {
            if (checkedStyles().isEmpty()) {
                JOptionPane.showMessageDialog(this, "Tick at least one launcher style.", "Launcher Settings",
                        JOptionPane.WARNING_MESSAGE);
                return;
            }
            apply();
            accepted = true;
            dispose();
        });
        cancel.addActionListener(e -> dispose());
        bar.add(ok);
        bar.add(cancel);
        return bar;
    }

    private void apply() {
        profile.setStyles(checkedStyles());
        profile.setMainStyle((LauncherStyle) mainStyle.getSelectedItem());
        profile.setJavaPackageWindows(packageWindows.isSelected());
        profile.setJavaPackageLinux(packageLinux.isSelected());
        profile.setDisplayName(displayName.getText());
        profile.setShortName(shortName.getText());
        profile.setOfflinePlayerName(playerName.getText());
        profile.setJarName(jarName.getText());
        profile.setVersion(version.getText());
        profile.setUploadUrl(uploadUrl.getText());
        settings.setSiteUrl(siteUrl.getText());
        settings.setWebRoot(webRoot.getText());
        settings.setLaunchersDir(launchersDir.getText());
    }

    private static void row(JPanel panel, String label, JTextField field, String value, String hint) {
        field.setText(value);
        panel.add(new JLabel(label));
        panel.add(field);
        panel.add(new JLabel(hint == null ? "" : hint), "wrap");
    }
}
