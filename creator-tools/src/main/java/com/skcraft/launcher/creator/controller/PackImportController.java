package com.skcraft.launcher.creator.controller;

import com.skcraft.concurrency.Deferred;
import com.skcraft.concurrency.Deferreds;
import com.skcraft.launcher.creator.dialog.PackManagerFrame;
import com.skcraft.launcher.creator.importer.ApiKeyStore;
import com.skcraft.launcher.creator.importer.CurseForgeApi;
import com.skcraft.launcher.creator.importer.CurseForgeClient;
import com.skcraft.launcher.creator.importer.ImportException;
import com.skcraft.launcher.creator.importer.ImportPlan;
import com.skcraft.launcher.creator.importer.PackFormat;
import com.skcraft.launcher.creator.importer.PackImporter;
import com.skcraft.launcher.creator.importer.PackSource;
import com.skcraft.launcher.creator.importer.ProcessCommandRunner;
import com.skcraft.launcher.creator.importer.ServerSetupRequest;
import com.skcraft.launcher.creator.model.creator.Pack;
import com.skcraft.launcher.dialog.ProgressDialog;
import com.skcraft.launcher.swing.SwingHelper;
import com.skcraft.launcher.util.SwingExecutor;

import javax.swing.*;
import java.io.File;
import java.io.IOException;

/**
 * Swing glue for "Import CurseForge/Modrinth Pack...": asks for a file, runs the import in the background and
 * adds the resulting pack to the workspace.
 */
public class PackImportController {

    private final PackManagerController manager;
    private final PackManagerFrame frame;

    public PackImportController(PackManagerController manager, PackManagerFrame frame) {
        this.manager = manager;
        this.frame = frame;
    }

    /** Runs the whole flow, starting with a file chooser. */
    public void start() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Choose a CurseForge or Modrinth pack");
        chooser.setFileSelectionMode(JFileChooser.FILES_ONLY);
        if (chooser.showOpenDialog(frame) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File input = chooser.getSelectedFile();

        try {
            ImportPlan plan;
            try (PackSource source = PackSource.open(input)) {
                plan = source.readPlan();
            }
            if (!manager.canAddPackDir(new File(manager.getWorkspaceDir(), plan.getSlug()))) {
                return;
            }
            CurseForgeApi api = null;
            if (plan.getFormat() == PackFormat.CURSEFORGE) {
                String key = requireApiKey();
                if (key == null) {
                    return;
                }
                api = new CurseForgeClient(key);
            }
            ServerOptionsPanel options = new ServerOptionsPanel(plan.getSlug(), api != null);
            if (!askOptions(options)) {
                return;
            }
            runImport(input, plan, api, api != null && options.isDownload(), options.request());
        } catch (ImportException | IOException e) {
            SwingHelper.showErrorDialog(frame, e.getMessage(), "Import Error", e);
        }
    }

    /** Shows the import options, re-showing until they are valid. */
    private boolean askOptions(ServerOptionsPanel options) {
        while (JOptionPane.showConfirmDialog(frame, options, "Import options",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION) {
            String problem = options.validationError();
            if (problem == null) {
                return true;
            }
            JOptionPane.showMessageDialog(frame, problem, "Import options", JOptionPane.WARNING_MESSAGE);
        }
        return false;
    }

    private String requireApiKey() throws IOException {
        ApiKeyStore store = ApiKeyStore.standard();
        String key = store.find();
        if (key == null) {
            key = JOptionPane.showInputDialog(frame, "This is a CurseForge pack, so a CurseForge API key is needed to look up the files.\n" +
                    "Paste your key (from console.curseforge.com). It is saved to " + store.getFile() + ".",
                    "CurseForge API Key", JOptionPane.QUESTION_MESSAGE);
            if (key == null || key.trim().isEmpty()) {
                return null;
            }
            store.save(key);
        }
        return key.trim();
    }

    private void runImport(File input, ImportPlan plan, CurseForgeApi api, boolean downloadServerPack,
                           ServerSetupRequest setup) {
        PackImporter importer = new PackImporter(input, plan, manager.getWorkspaceDir(), api,
                PackManagerController::addDefaultConfig, downloadServerPack, setup, new ProcessCommandRunner());
        Deferred<?> deferred = Deferreds.makeDeferred(manager.getExecutor().submit(importer), manager.getExecutor())
                .handleAsync(result -> {
                    Pack pack = new Pack();
                    pack.setLocation(result.getPackDir().getAbsolutePath());
                    pack.createGuideFolders();
                    if (manager.addPackToWorkspace(pack)) {
                        showReport(result.getReport());
                    }
                }, ex -> {
                }, SwingExecutor.INSTANCE);
        ProgressDialog.showProgress(frame, deferred, importer, "Importing pack...", "Importing pack...");
        SwingHelper.addErrorDialogCallback(frame, deferred);
    }

    private void showReport(String report) {
        JTextArea area = new JTextArea(report, 24, 80);
        area.setEditable(false);
        area.setCaretPosition(0);
        JOptionPane.showMessageDialog(frame, new JScrollPane(area), "Import Complete", JOptionPane.INFORMATION_MESSAGE);
    }
}
