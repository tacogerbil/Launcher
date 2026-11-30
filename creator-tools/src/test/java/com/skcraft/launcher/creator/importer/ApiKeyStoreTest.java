package com.skcraft.launcher.creator.importer;

import org.junit.Assume;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.HashMap;

import static org.junit.Assert.*;

public class ApiKeyStoreTest {

    @Rule public TemporaryFolder tmp = new TemporaryFolder();

    @Test
    public void savedKeyFileAndNewDirAreOwnerOnly() throws Exception {
        Assume.assumeTrue(tmp.getRoot().toPath().getFileSystem().supportedFileAttributeViews().contains("posix"));
        File file = new File(new File(tmp.getRoot(), "newdir"), "key");
        ApiKeyStore store = new ApiKeyStore(new HashMap<String, String>(), file);
        store.save(" secret ");
        store.save("secret2");
        assertEquals("rw-------", PosixFilePermissions.toString(Files.getPosixFilePermissions(file.toPath())));
        assertEquals("rwx------", PosixFilePermissions.toString(Files.getPosixFilePermissions(file.getParentFile().toPath())));
        assertEquals("secret2", store.find());
        assertEquals("no temp file left behind", 1, file.getParentFile().list().length);
    }
}
