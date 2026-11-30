package com.skcraft.launcher.creator.dialog;

import com.skcraft.launcher.creator.branding.SettingsStore;
import com.skcraft.launcher.creator.cards.PackCard;
import com.skcraft.launcher.swing.SwingHelper;
import net.miginfocom.swing.MigLayout;

import javax.imageio.ImageIO;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.WindowConstants;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.Dimension;
import java.awt.Image;
import java.awt.Window;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;

/** Shows a pack's card picture and lets the user choose or remove it. The picture is stored as {@code card.png}. */
public class CardImageDialog extends JDialog {

    private static final int THUMB_W = 240;
    private static final int THUMB_H = 150;

    private final File packDir;
    private final SettingsStore settings = SettingsStore.standard();
    private final JLabel preview = new JLabel("", SwingConstants.CENTER);
    private final JButton remove = new JButton("Remove");

    /**
     * Creates the dialog.
     *
     * @param parent the owner window
     * @param packName the pack's name, shown in the title
     * @param packDir the pack folder
     */
    public CardImageDialog(Window parent, String packName, File packDir) {
        super(parent, "Card Image - " + packName, ModalityType.DOCUMENT_MODAL);
        this.packDir = packDir;
        setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
        initComponents();
        refresh();
        pack();
        setResizable(false);
        setLocationRelativeTo(parent);
    }

    private void initComponents() {
        preview.setPreferredSize(new Dimension(THUMB_W, THUMB_H));
        preview.setOpaque(true);
        preview.setBackground(new java.awt.Color(0x20242C));
        preview.setForeground(java.awt.Color.LIGHT_GRAY);
        JButton choose = new JButton("Choose...");
        JButton close = new JButton("Close");
        choose.addActionListener(e -> choose());
        remove.addActionListener(e -> remove());
        close.addActionListener(e -> dispose());

        JPanel container = new JPanel(new MigLayout("insets dialog"));
        container.add(preview, "wrap, gapbottom unrel");
        container.add(choose, "split 3, sizegroup bttn");
        container.add(remove, "sizegroup bttn");
        container.add(close, "sizegroup bttn");
        add(container);
        getRootPane().setDefaultButton(close);
    }

    private void choose() {
        JFileChooser chooser = new JFileChooser(OverrideRow.startFolder(settings.lastImageDir(),
                new File(System.getProperty("user.home"))));
        chooser.setDialogTitle("Choose a card image");
        chooser.setFileFilter(new FileNameExtensionFilter("Pictures (png, jpg, jpeg, gif)",
                "png", "jpg", "jpeg", "gif"));
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        File picked = chooser.getSelectedFile();
        try {
            PackCard.store(picked, packDir);
        } catch (IOException e) {
            SwingHelper.showErrorDialog(this, "Could not use that picture: " + e.getMessage(), "Card Image", e);
            return;
        }
        try {
            settings.rememberImageDir(picked.getAbsoluteFile().getParent());
        } catch (IOException ignored) {
            // Remembering the folder is a convenience; the card itself is already saved.
        }
        refresh();
    }

    private void remove() {
        try {
            PackCard.remove(packDir, String.valueOf(System.currentTimeMillis()));
        } catch (IOException e) {
            SwingHelper.showErrorDialog(this, "Could not remove the card image: " + e.getMessage(), "Card Image", e);
        }
        refresh();
    }

    private void refresh() {
        File card = PackCard.file(packDir);
        BufferedImage image = null;
        if (card.isFile()) {
            try {
                image = ImageIO.read(card);
            } catch (IOException ignored) {
                // Shown as "No card image" below.
            }
        }
        remove.setEnabled(image != null);
        preview.setIcon(image == null ? null : new ImageIcon(thumbnail(image)));
        preview.setText(image == null ? "No card image" : null);
    }

    private static Image thumbnail(BufferedImage image) {
        double factor = Math.min(THUMB_W / (double) image.getWidth(), THUMB_H / (double) image.getHeight());
        int w = Math.max(1, (int) Math.round(image.getWidth() * Math.min(1.0, factor)));
        int h = Math.max(1, (int) Math.round(image.getHeight() * Math.min(1.0, factor)));
        return image.getScaledInstance(w, h, Image.SCALE_SMOOTH);
    }
}
