package com.skcraft.launcher.creator.cards;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class CardPublisherTest {

    @Rule public TemporaryFolder tmp = new TemporaryFolder();

    private static void write(File f, String text) throws Exception {
        f.getParentFile().mkdirs();
        Files.write(f.toPath(), text.getBytes(StandardCharsets.UTF_8));
    }

    private static String read(File f) throws Exception {
        return new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8);
    }

    @Test
    public void copiesCardToCardsFolderUsingTheKey() throws Exception {
        File pack = tmp.newFolder("pack");
        File dest = tmp.newFolder("dest");
        write(PackCard.file(pack), "new");
        assertTrue(CardPublisher.publish(pack, dest, "My Pack"));
        assertEquals("new", read(new File(dest, "cards/my-pack.png")));
    }

    @Test
    public void overwritesExistingServerCard() throws Exception {
        File pack = tmp.newFolder("pack");
        File dest = tmp.newFolder("dest");
        write(CardPublisher.target(dest, "p"), "old");
        write(PackCard.file(pack), "new");
        CardPublisher.publish(pack, dest, "p");
        assertEquals("new", read(CardPublisher.target(dest, "p")));
        assertFalse(new File(dest, "cards/p.png.tmp").exists());
    }

    @Test
    public void packWithoutCardLeavesServerCardAlone() throws Exception {
        File pack = tmp.newFolder("pack");
        File dest = tmp.newFolder("dest");
        write(CardPublisher.target(dest, "p"), "old");
        assertFalse(CardPublisher.publish(pack, dest, "p"));
        assertEquals("old", read(CardPublisher.target(dest, "p")));
    }

    @Test
    public void fitScalesDownOnlyAndKeepsAspect() {
        assertEquals(1024, PackCard.fit(2048, 1024, 1024)[0]);
        assertEquals(512, PackCard.fit(2048, 1024, 1024)[1]);
        assertEquals(512, PackCard.fit(1024, 2048, 1024)[0]);
        assertEquals(300, PackCard.fit(300, 200, 1024)[0]);
    }

    @Test
    public void removeMovesTheCardAside() throws Exception {
        File pack = tmp.newFolder("pack");
        write(PackCard.file(pack), "x");
        File moved = PackCard.remove(pack, "123");
        assertEquals("card.png.removed-123", moved.getName());
        assertFalse(PackCard.file(pack).exists());
        assertEquals(null, PackCard.remove(pack, "124"));
    }

    @Test(expected = java.io.IOException.class)
    public void unreadableImageChangesNothing() throws Exception {
        File pack = tmp.newFolder("pack");
        File bad = tmp.newFile("bad.png");
        write(bad, "not an image");
        try {
            PackCard.store(bad, pack);
        } finally {
            assertFalse(PackCard.file(pack).exists());
        }
    }
}
