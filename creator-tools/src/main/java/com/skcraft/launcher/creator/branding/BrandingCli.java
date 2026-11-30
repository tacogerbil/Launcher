package com.skcraft.launcher.creator.branding;

import com.skcraft.launcher.creator.model.swing.ListingType;

import java.io.File;
import java.time.LocalDateTime;

/**
 * Headless dev tool: {@code java -cp creator-tools.jar com.skcraft.launcher.creator.branding.BrandingCli
 * <workspace dir> <web root> <site url>}. Uses the workspace's saved profile (or defaults) and writes under the
 * given web root, so point it at a scratch folder.
 */
public final class BrandingCli {

    private BrandingCli() {
    }

    public static void main(String[] args) throws Exception {
        if (args.length != 3) {
            System.err.println("usage: BrandingCli <workspace dir> <web root> <site url>");
            System.exit(2);
        }
        File workspace = new File(args[0]);
        ProfileStore store = new ProfileStore(workspace);
        BrandingSettings settings = new BrandingSettings();
        settings.setWebRoot(args[1]);
        settings.setSiteUrl(args[2]);
        BrandingProfile profile = store.load(workspace.getName());
        LauncherBuilder builder = new LauncherBuilder(profile, settings,
                new File(workspace, "_upload"), ListingType.PHP, store.readOverrides(),
                Templates::bundled, LocalDateTime::now);
        System.out.println(builder.call().summary());
    }
}
