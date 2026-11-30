package com.skcraft.launcher.creator.branding.packages;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.nio.file.Files;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class FileReplacerTest {

    @Rule
    public TemporaryFolder tmp = new TemporaryFolder();

    @Test
    public void oldFileIsBackedUpKeepingItsExtension() throws Exception {
        File target = tmp.newFile("Pack-linux.tar.gz");
        Files.write(target.toPath(), "old".getBytes());
        File temp = tmp.newFile("Pack-linux.tar.gz.tmp");
        Files.write(temp.toPath(), "new".getBytes());
        List<String> log = new ArrayList<>();
        FileReplacer.replace(temp, target, LocalDateTime.of(2026, 11, 29, 12, 0, 5), log);
        assertEquals("new", new String(Files.readAllBytes(target.toPath())));
        File old = new File(tmp.getRoot(), "old/Pack-linux-20261129-120005.tar.gz");
        assertTrue(log.toString(), old.isFile());
        assertEquals("old", new String(Files.readAllBytes(old.toPath())));
    }
}
