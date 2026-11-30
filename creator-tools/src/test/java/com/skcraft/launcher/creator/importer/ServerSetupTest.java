package com.skcraft.launcher.creator.importer;

import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.FileOutputStream;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.Assert.*;

public class ServerSetupTest {

    @Rule public TemporaryFolder tmp = new TemporaryFolder();

    /** Records installer calls; optionally creates run.sh like the real installer. */
    static class FakeRunner implements CommandRunner {
        final List<List<String>> commands = new ArrayList<>();
        final List<File> cwds = new ArrayList<>();
        int installerExit = 0;

        @Override
        public int run(List<String> command, File cwd, File log, long timeoutSeconds) throws java.io.IOException {
            if (command.contains("-version")) {
                Files.write(log.toPath(), "openjdk version \"17.0.1\"\n".getBytes("UTF-8"));
                return 0;
            }
            commands.add(command);
            cwds.add(cwd);
            Files.write(new File(cwd, "run.sh").toPath(), "#!/bin/sh\n".getBytes("UTF-8"));
            return installerExit;
        }
    }

    private File zip(String... namesAndContents) throws Exception {
        File f = tmp.newFile();
        try (ZipOutputStream out = new ZipOutputStream(new FileOutputStream(f))) {
            for (int i = 0; i < namesAndContents.length; i += 2) {
                out.putNextEntry(new ZipEntry(namesAndContents[i]));
                out.write(namesAndContents[i + 1].getBytes("UTF-8"));
                out.closeEntry();
            }
        }
        return f;
    }

    private File target() {
        return new File(tmp.getRoot(), "server");
    }

    @Test
    public void runsInstallerCopiesPropertiesAndWritesEulaOnlyWhenAccepted() throws Exception {
        File z = zip("forge-1.20.1-x-installer.jar", "jar", "default-server.properties", "a=b", "mods/m.jar", "m");
        FakeRunner runner = new FakeRunner();
        ServerSetupOutcome o = new ServerSetup(z, target(), "java", true, runner).run();
        assertTrue(o.getError(), o.isOk());
        assertEquals(java.util.Arrays.asList("java", "-jar", "forge-1.20.1-x-installer.jar", "--installServer"), runner.commands.get(0));
        assertEquals(target().getAbsoluteFile(), runner.cwds.get(0).getAbsoluteFile());
        assertTrue(new File(target(), "mods/m.jar").isFile());
        assertEquals("a=b", new String(Files.readAllBytes(new File(target(), "server.properties").toPath())));
        assertTrue(new String(Files.readAllBytes(new File(target(), "eula.txt").toPath())).contains("eula=true"));
        assertTrue(new File(target(), "run.sh").canExecute());
        assertTrue(o.render().contains("openjdk version"));
    }

    @Test
    public void noEulaFileWithoutAcceptance() throws Exception {
        File z = zip("x-installer.jar", "jar");
        ServerSetupOutcome o = new ServerSetup(z, target(), "java", false, new FakeRunner()).run();
        assertTrue(o.isOk());
        assertFalse(new File(target(), "eula.txt").exists());
        assertTrue(o.render().contains("accept the EULA in eula.txt before first start"));
    }

    @Test
    public void existingServerPropertiesIsKept() throws Exception {
        File z = zip("x-installer.jar", "jar", "server.properties", "keep", "default-server.properties", "other");
        new ServerSetup(z, target(), "java", false, new FakeRunner()).run();
        assertEquals("keep", new String(Files.readAllBytes(new File(target(), "server.properties").toPath())));
    }

    @Test
    public void zipSlipIsRejectedAndNothingExtracted() throws Exception {
        File z = zip("ok.txt", "1", "../evil.txt", "x");
        ServerSetupOutcome o = new ServerSetup(z, target(), "java", true, new FakeRunner()).run();
        assertFalse(o.isOk());
        assertTrue(o.getError().contains("Unsafe path"));
        assertFalse(new File(target(), "ok.txt").exists());
        assertFalse(new File(tmp.getRoot(), "evil.txt").exists());
    }

    @Test
    public void nonEmptyTargetIsRejected() throws Exception {
        File t = target();
        assertTrue(t.mkdirs());
        Files.write(new File(t, "world").toPath(), "w".getBytes("UTF-8"));
        FakeRunner runner = new FakeRunner();
        ServerSetupOutcome o = new ServerSetup(zip("x-installer.jar", "jar"), t, "java", true, runner).run();
        assertFalse(o.isOk());
        assertTrue(o.getError().contains("not empty"));
        assertTrue(runner.commands.isEmpty());
    }

    @Test
    public void emptyTargetIsAccepted() throws Exception {
        assertTrue(target().mkdirs());
        assertTrue(new ServerSetup(zip("a.txt", "1"), target(), "java", false, new FakeRunner()).run().isOk());
    }

    @Test
    public void noInstallerSkipsInstallStep() throws Exception {
        FakeRunner runner = new FakeRunner();
        ServerSetupOutcome o = new ServerSetup(zip("a.txt", "1"), target(), "java", false, runner).run();
        assertTrue(o.isOk());
        assertTrue(runner.commands.isEmpty());
        assertTrue(o.render().contains("install step skipped"));
    }

    @Test
    public void twoInstallersIsAnError() throws Exception {
        ServerSetupOutcome o = new ServerSetup(zip("a-installer.jar", "1", "b-installer.jar", "2"), target(), "java", false,
                new FakeRunner()).run();
        assertFalse(o.isOk());
        assertTrue(o.getError().contains("more than one installer"));
    }

    @Test
    public void installerFailureNamesTheLog() throws Exception {
        FakeRunner runner = new FakeRunner();
        runner.installerExit = 1;
        ServerSetupOutcome o = new ServerSetup(zip("x-installer.jar", "jar"), target(), "java", true, runner).run();
        assertFalse(o.isOk());
        assertTrue(o.getError().contains("installer-run.log"));
        assertFalse(new File(target(), "eula.txt").exists());
    }

    @Test
    public void javaLocatorUsesJavaHomeOnlyIfPresent() throws Exception {
        assertEquals("java", JavaLocator.find(null));
        assertEquals("java", JavaLocator.find(tmp.getRoot().getPath()));
        File bin = tmp.newFolder("jh", "bin");
        File j = new File(bin, "java");
        assertTrue(j.createNewFile());
        assertEquals(j.getAbsolutePath(), JavaLocator.find(new File(tmp.getRoot(), "jh").getPath()));
    }
}
