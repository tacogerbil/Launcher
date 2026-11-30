package com.skcraft.launcher.creator.cards;

import com.skcraft.launcher.creator.branding.SafeWrite;

import javax.imageio.ImageIO;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;

/** A pack's card picture as stored in the pack folder: {@code card.png}, at most 1920 pixels on the long side. */
public final class PackCard {

    /** The longest side a stored card may have. */
    public static final int MAX_SIDE = 1920;
    private static final String FILE_NAME = "card.png";

    private PackCard() {
    }

    /**
     * Where a pack keeps its card picture (the file may not exist).
     *
     * @param packDir the pack folder
     * @return {@code <packDir>/card.png}
     */
    public static File file(File packDir) {
        return new File(packDir, FILE_NAME);
    }

    /**
     * The size after scaling down so the long side is at most {@code max}, keeping the aspect ratio. Never scales up.
     *
     * @param width the original width
     * @param height the original height
     * @param max the longest side allowed
     * @return {width, height}
     */
    public static int[] fit(int width, int height, int max) {
        int longSide = Math.max(width, height);
        if (longSide <= max) {
            return new int[] {width, height};
        }
        double factor = max / (double) longSide;
        return new int[] {Math.max(1, (int) Math.round(width * factor)), Math.max(1, (int) Math.round(height * factor))};
    }

    /**
     * Reads a picture, scales it down if needed and stores it as the pack's {@code card.png}. If the picture cannot be
     * read nothing is changed.
     *
     * @param source the picture chosen by the user
     * @param packDir the pack folder
     * @throws IOException if the file is not a readable picture or the card cannot be written
     */
    public static void store(File source, File packDir) throws IOException {
        BufferedImage image = ImageIO.read(source);
        if (image == null) {
            throw new IOException(source.getName() + " is not a picture that can be read.");
        }
        BufferedImage scaled = scaleDown(image, MAX_SIDE);
        SafeWrite.replace(file(packDir), temp -> {
            if (!ImageIO.write(scaled, "png", temp)) {
                throw new IOException("No PNG writer available");
            }
        });
    }

    /**
     * Moves the card out of the way (to {@code card.png.removed-<stamp>}) instead of deleting it.
     *
     * @param packDir the pack folder
     * @param stamp text that makes the new name unique, such as a timestamp
     * @return the moved file, or null if the pack had no card
     * @throws IOException if the move fails
     */
    public static File remove(File packDir, String stamp) throws IOException {
        File card = file(packDir);
        if (!card.isFile()) {
            return null;
        }
        File moved = new File(packDir, FILE_NAME + ".removed-" + stamp);
        Files.move(card.toPath(), moved.toPath());
        return moved;
    }

    static BufferedImage scaleDown(BufferedImage image, int max) {
        int[] size = fit(image.getWidth(), image.getHeight(), max);
        if (size[0] == image.getWidth() && size[1] == image.getHeight()) {
            return image;
        }
        BufferedImage out = new BufferedImage(size[0], size[1], BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = out.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.drawImage(image, 0, 0, size[0], size[1], null);
        g.dispose();
        return out;
    }
}
