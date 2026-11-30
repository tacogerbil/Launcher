package com.skcraft.launcher.creator.controller;

import com.skcraft.concurrency.Deferred;
import com.skcraft.concurrency.Deferreds;
import com.skcraft.launcher.creator.branding.BrandingException;
import com.skcraft.launcher.creator.branding.BrandingPlan;
import com.skcraft.launcher.creator.branding.BrandingProfile;
import com.skcraft.launcher.creator.branding.BrandingSettings;
import com.skcraft.launcher.creator.branding.BrandingUrls;
import com.skcraft.launcher.creator.branding.BuildResult;
import com.skcraft.launcher.creator.branding.LauncherBuilder;
import com.skcraft.launcher.creator.branding.ProfileStore;
import com.skcraft.launcher.creator.branding.SettingsStore;
import com.skcraft.launcher.creator.branding.LauncherStyle;
import com.skcraft.launcher.creator.branding.Templates;
import com.skcraft.launcher.creator.branding.packages.JavaPackager;
import com.skcraft.launcher.creator.dialog.LauncherSettingsDialog;
import com.skcraft.launcher.creator.dialog.PackManagerFrame;
import com.skcraft.launcher.dialog.ProgressDialog;
import com.skcraft.launcher.swing.SwingHelper;
import com.skcraft.launcher.util.SwingExecutor;

import javax.swing.*;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.time.LocalDateTime;
import java.util.Properties;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

/**
 * Swing glue for "Launcher Settings..." and "Build Launcher": edits and saves the branding profile, then runs
 * {@link LauncherBuilder} in the background.
 */
public class LauncherBrandingController {

    private final PackManagerController manager;
    private final PackManagerFrame frame;
    private final ProfileStore profiles;
    private final SettingsStore settingsStore = SettingsStore.standard();

    public LauncherBrandingController(PackManagerController manager, PackManagerFrame frame) {
        this.manager = manager;
        this.frame = frame;
        this.profiles = new ProfileStore(manager.getWorkspaceDir());
    }

    /** Opens the settings form; saves when the owner confirms. Returns true if saved. */
    public boolean editSettings() {
        try {
            BrandingProfile profile = profiles.load(manager.getWorkspaceDir().getName());
            BrandingSettings settings = settingsStore.load(templateSiteUrl());
            if (!LauncherSettingsDialog.show(frame, profile, settings, profiles)) {
                return false;
            }
            profiles.save(profile);
            settingsStore.save(settings);
            return true;
        } catch (IOException e) {
            SwingHelper.showErrorDialog(frame, "Could not load or save launcher settings: " + e.getMessage(),
                    "Launcher Settings", e);
            return false;
        }
    }

    /** Builds the branded launcher; opens the settings form first if none were saved for this pack yet. */
    public void build() {
        try {
            if (!profileSaved() && !editSettings()) {
                return;
            }
            BrandingProfile profile = profiles.load(manager.getWorkspaceDir().getName());
            BrandingSettings settings = settingsStore.load(templateSiteUrl());
            BrandingPlan.validate(profile);
            BrandingUrls.uploadUrl(profile, settings, manager.getDistDir());
            LauncherBuilder builder = new LauncherBuilder(profile, settings, manager.getDistDir(),
                    manager.getWorkspace().getPackageListingType(), profiles.readOverrides(), Templates::bundled,
                    LocalDateTime::now, new JavaPackager(manager.getWorkspaceDir(), Templates.bundledWindowsStub()));
            run(builder);
        } catch (BrandingException | IOException e) {
            SwingHelper.showErrorDialog(frame, e.getMessage(), "Build Launcher", e);
        }
    }

    private void run(LauncherBuilder builder) {
        Deferred<?> deferred = Deferreds.makeDeferred(manager.getExecutor().submit(builder), manager.getExecutor())
                .handleAsync(this::showResult, ex -> {
                }, SwingExecutor.INSTANCE);
        ProgressDialog.showProgress(frame, deferred, builder, "Building launcher...", "Building launcher...");
        SwingHelper.addErrorDialogCallback(frame, deferred);
    }

    private void showResult(BuildResult result) {
        JTextArea area = new JTextArea(result.summary(), 18, 80);
        area.setEditable(false);
        area.setCaretPosition(0);
        JOptionPane.showMessageDialog(frame, new JScrollPane(area), "Launcher Built", JOptionPane.INFORMATION_MESSAGE);
    }

    private boolean profileSaved() {
        return new File(profiles.overridesDir().getParentFile(), "launcher-profile.json").isFile();
    }

    /** Reads the site (scheme and host) from the bundled launcher template's news URL, as a first guess. */
    private String templateSiteUrl() {
        try (InputStream in = Templates.bundled(LauncherStyle.DEFAULT).getLauncherJar().open()) {
            return BrandingUrls.siteOf(templateNewsUrl(in));
        } catch (IOException e) {
            return "";
        }
    }

    private static String templateNewsUrl(InputStream jar) throws IOException {
        try (ZipInputStream zip = new ZipInputStream(jar)) {
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                if (entry.getName().equals("com/skcraft/launcher/launcher.properties")) {
                    Properties properties = new Properties();
                    properties.load(zip);
                    return properties.getProperty("newsUrl", "");
                }
            }
        }
        return "";
    }
}
