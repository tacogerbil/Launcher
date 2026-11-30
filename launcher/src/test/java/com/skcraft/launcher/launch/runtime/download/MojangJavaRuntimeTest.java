package com.skcraft.launcher.launch.runtime.download;

import com.skcraft.launcher.util.Environment;
import com.skcraft.launcher.util.Platform;
import org.junit.Test;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;

import static org.junit.Assert.*;

public class MojangJavaRuntimeTest {

    private static final String INDEX = "{\"linux\":{\"java-runtime-gamma\":[{\"availability\":{\"group\":1,\"progress\":100},"
            + "\"manifest\":{\"sha1\":\"abc\",\"size\":10,\"url\":\"https://example.invalid/m.json\"},"
            + "\"version\":{\"name\":\"17.0.15\",\"released\":\"x\"}}],\"minecraft-java-exe\":[]},"
            + "\"windows-x64\":{}}";

    private static final String MANIFEST = "{\"files\":{"
            + "\"bin\":{\"type\":\"directory\"},"
            + "\"bin/java\":{\"type\":\"file\",\"executable\":true,\"downloads\":{\"lzma\":{\"sha1\":\"l\",\"size\":1,\"url\":\"u\"},"
            + "\"raw\":{\"sha1\":\"b6ea\",\"size\":12368,\"url\":\"https://example.invalid/java\"}}},"
            + "\"release\":{\"type\":\"file\",\"executable\":false,\"downloads\":{\"raw\":{\"sha1\":\"bcbe\",\"size\":5,\"url\":\"https://example.invalid/r\"}}},"
            + "\"legal/a/LICENSE\":{\"type\":\"link\",\"target\":\"../b/LICENSE\"}}}";

    private static byte[] b(String s) {
        return s.getBytes(StandardCharsets.UTF_8);
    }

    private static Environment env(Platform p, String arch) {
        return new Environment(p, "1", arch);
    }

    @Test
    public void platformKeys() {
        assertEquals("linux", MojangJavaIndex.platformKey(env(Platform.LINUX, "amd64")).get());
        assertEquals("linux-i386", MojangJavaIndex.platformKey(env(Platform.LINUX, "i386")).get());
        assertEquals("windows-x64", MojangJavaIndex.platformKey(env(Platform.WINDOWS, "amd64")).get());
        assertEquals("windows-x86", MojangJavaIndex.platformKey(env(Platform.WINDOWS, "x86")).get());
        assertEquals("windows-arm64", MojangJavaIndex.platformKey(env(Platform.WINDOWS, "aarch64")).get());
        assertEquals("mac-os", MojangJavaIndex.platformKey(env(Platform.MAC_OS_X, "x86_64")).get());
        assertEquals("mac-os-arm64", MojangJavaIndex.platformKey(env(Platform.MAC_OS_X, "aarch64")).get());
        assertFalse(MojangJavaIndex.platformKey(env(Platform.LINUX, "aarch64")).isPresent());
        assertFalse(MojangJavaIndex.platformKey(env(Platform.SOLARIS, "amd64")).isPresent());
    }

    @Test
    public void indexLookup() throws IOException {
        MojangJavaIndex index = MojangJavaIndex.parse(b(INDEX));
        assertEquals("https://example.invalid/m.json", index.findManifest("linux", "java-runtime-gamma").get().url);
        assertEquals("17.0.15", index.findVersionName("linux", "java-runtime-gamma"));
        assertFalse(index.findManifest("linux", "minecraft-java-exe").isPresent());
        assertFalse(index.findManifest("windows-x64", "java-runtime-gamma").isPresent());
        assertFalse(index.findManifest("nope", "java-runtime-gamma").isPresent());
    }

    @Test(expected = IOException.class)
    public void emptyIndexRejected() throws IOException {
        MojangJavaIndex.parse(b("{}"));
    }

    @Test
    public void manifestParses() throws IOException {
        RuntimeManifest m = RuntimeManifest.parse(b(MANIFEST));
        assertEquals(4, m.files.size());
        assertTrue(m.files.get("bin/java").executable);
        assertEquals("b6ea", m.files.get("bin/java").raw().sha1);
        assertEquals("../b/LICENSE", m.files.get("legal/a/LICENSE").target);
    }

    @Test(expected = IOException.class)
    public void traversalRejected() throws IOException {
        RuntimeManifest.parse(b("{\"files\":{\"../evil\":{\"type\":\"directory\"}}}"));
    }

    @Test(expected = IOException.class)
    public void escapingLinkRejected() throws IOException {
        RuntimeManifest.parse(b("{\"files\":{\"a/l\":{\"type\":\"link\",\"target\":\"../../x\"}}}"));
    }

    @Test(expected = IOException.class)
    public void fileWithoutRawRejected() throws IOException {
        RuntimeManifest.parse(b("{\"files\":{\"f\":{\"type\":\"file\"}}}"));
    }

    @Test
    public void installLayoutMatchesFinder() {
        File dir = RuntimeManifest.installDir(new File("/base"), "java-runtime-gamma", "linux");
        assertEquals(new File("/base/runtime/java-runtime-gamma/linux/java-runtime-gamma"), dir);
    }

    @Test
    public void stagerVerifiesHashAndSetsExecutable() throws Exception {
        File tmp = java.nio.file.Files.createTempDirectory("stager").toFile();
        File blob = new File(tmp, "blob");
        com.google.common.io.Files.write("hello", blob, StandardCharsets.UTF_8);
        String sha1 = com.google.common.hash.Hashing.sha1().hashString("hello", StandardCharsets.UTF_8).toString();

        String json = "{\"files\":{\"bin\":{\"type\":\"directory\"},\"bin/java\":{\"type\":\"file\",\"executable\":true,"
                + "\"downloads\":{\"raw\":{\"sha1\":\"" + sha1 + "\",\"size\":5,\"url\":\"https://example.invalid/x\"}}}}}";
        java.util.Map<String, File> blobs = new java.util.HashMap<String, File>();
        blobs.put(sha1, blob);

        File staged = new File(tmp, "ok");
        RuntimeStager.stage(RuntimeManifest.parse(b(json)), blobs, staged);
        assertTrue(new File(staged, "bin/java").canExecute());
        RuntimeStager.writeReleaseIfMissing(staged, "17.0.15");
        assertTrue(new File(staged, "release").isFile());

        blobs.put(sha1, new File(tmp, "missing-or-wrong"));
        com.google.common.io.Files.write("tampered", blobs.get(sha1), StandardCharsets.UTF_8);
        try {
            RuntimeStager.stage(RuntimeManifest.parse(b(json)), blobs, new File(tmp, "bad"));
            fail("expected hash mismatch");
        } catch (IOException expected) {
            assertTrue(expected.getMessage().contains("SHA-1"));
        }
    }
}
