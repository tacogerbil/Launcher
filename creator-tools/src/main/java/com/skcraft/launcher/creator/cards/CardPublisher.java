package com.skcraft.launcher.creator.cards;

import com.skcraft.launcher.model.modpack.CardImages;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;

/** Copies a pack's card picture into the build output so the web server serves it at {@code cards/<key>.png}. */
public final class CardPublisher {

    private CardPublisher() {
    }

    /**
     * Where the card of a pack goes inside a build output folder.
     *
     * @param destDir the build output folder (the one that holds packages.json)
     * @param packName the pack's manifest name
     * @return {@code <destDir>/cards/<key>.png}
     */
    public static File target(File destDir, String packName) {
        return new File(destDir, CardImages.relativePath(packName));
    }

    /**
     * Copies the pack's card (if it has one) to the build output, overwriting. A pack without a card leaves any card
     * already on the server alone.
     *
     * @param packDir the pack folder
     * @param destDir the build output folder
     * @param packName the pack's manifest name
     * @return true if a card was copied, false if the pack has none
     * @throws IOException if the copy fails
     */
    public static boolean publish(File packDir, File destDir, String packName) throws IOException {
        File card = PackCard.file(packDir);
        if (!card.isFile()) {
            return false;
        }
        File target = target(destDir, packName);
        File parent = target.getParentFile();
        if (!parent.isDirectory() && !parent.mkdirs()) {
            throw new IOException("Cannot create " + parent);
        }
        File temp = new File(parent, target.getName() + ".tmp");
        try {
            Files.copy(card.toPath(), temp.toPath(), StandardCopyOption.REPLACE_EXISTING);
            Files.move(temp.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING);
        } finally {
            temp.delete();
        }
        return true;
    }
}
