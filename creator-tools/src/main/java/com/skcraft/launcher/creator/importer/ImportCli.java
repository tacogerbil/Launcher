package com.skcraft.launcher.creator.importer;

import com.skcraft.launcher.creator.controller.PackManagerController;

import java.io.File;

/**
 * Headless dev tool: {@code ImportCli <pack> <workspace> [--server-pack-lookup-only | --download-server-pack | --setup-server <dir> [--accept-eula] [--build-server-from-pack]]}.
 * Lookup-only skips the import and just prints the server pack lookup for a CurseForge zip.
 */
public final class ImportCli {

    private ImportCli() {
    }

    public static void main(String[] args) throws Exception {
        String flag = args.length >= 3 ? args[2] : "";
        ServerSetupRequest setup = parseSetup(args);
        if (setup == null && (args.length < 2 || args.length > 3 || flag.equals("--setup-server"))) {
            System.err.println("usage: ImportCli <pack file> <workspace dir> [--server-pack-lookup-only | --download-server-pack"
                    + " | --setup-server <dir> [--accept-eula] [--build-server-from-pack]]");
            System.exit(2);
        }
        File input = new File(args[0]);
        ImportPlan plan;
        try (PackSource source = PackSource.open(input)) {
            plan = source.readPlan();
        }
        CurseForgeApi api = null;
        if (plan.getFormat() == PackFormat.CURSEFORGE) {
            String key = ApiKeyStore.standard().find();
            if (key == null) {
                throw new ImportException("No CurseForge API key (set " + ApiKeyStore.ENV_NAME + ").");
            }
            api = new CurseForgeClient(key);
        }
        if (flag.equals("--server-pack-lookup-only")) {
            lookupOnly(input, plan, api);
            return;
        }
        PackImporter.Result result = new PackImporter(input, plan, new File(args[1]), api,
                PackManagerController::addDefaultConfig, flag.equals("--download-server-pack") || setup != null, setup, new ProcessCommandRunner()).call();
        System.out.println(result.getReport());
        System.out.println("Pack dir: " + result.getPackDir());
    }

    /** Parses {@code --setup-server <dir> [--accept-eula] [--build-server-from-pack]}; null if not given. */
    private static ServerSetupRequest parseSetup(String[] args) {
        if (args.length < 4 || !args[2].equals("--setup-server")) {
            return null;
        }
        boolean eula = false;
        boolean force = false;
        for (int i = 4; i < args.length; i++) {
            eula |= args[i].equals("--accept-eula");
            force |= args[i].equals("--build-server-from-pack");
        }
        return new ServerSetupRequest(new File(args[3]), eula, force);
    }

    private static void lookupOnly(File input, ImportPlan plan, CurseForgeApi api) {
        if (api == null) {
            System.out.println(ServerPackOutcome.notChecked().render());
            return;
        }
        ServerPackFinder.Result r = new ServerPackFinder(api).find(plan, input);
        ServerPackInfo p = r.getPack();
        System.out.println(p == null ? (r.isFailed() ? "lookup failed: " : "not found: ") + r.getMessage()
                : "project " + p.getModId() + " / server file " + p.getFileId() + " " + p.getFileName() + " "
                + p.getLength() + " bytes sha1=" + p.getSha1() + "\ndownloadUrl " + (p.getDownloadUrl() != null ? "present" : "null")
                + "\npage " + p.getPageUrl());
        System.out.println("--- report section ---\n" + ServerPackOutcome.fromLookup(r).render());
    }
}
