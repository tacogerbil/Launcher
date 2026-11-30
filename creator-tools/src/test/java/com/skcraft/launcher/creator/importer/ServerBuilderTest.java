package com.skcraft.launcher.creator.importer;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TemporaryFolder;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.Assert.*;

public class ServerBuilderTest {

    @Rule public TemporaryFolder tmp = new TemporaryFolder();

    static class FakeRunner implements CommandRunner {
        final List<List<String>> commands = new ArrayList<>();

        @Override
        public int run(List<String> command, File cwd, File log, long timeoutSeconds) throws IOException {
            if (command.contains("-version")) {
                Files.write(log.toPath(), "openjdk version \"17\"\n".getBytes("UTF-8"));
                return 0;
            }
            commands.add(command);
            return 0;
        }
    }

    static class FakeHttp implements HttpFetcher {
        final List<String> urls = new ArrayList<>();
        final Map<String, String> bodies = new HashMap<>();

        @Override
        public String getText(String url) {
            return bodies.get(url);
        }

        @Override
        public void download(String url, File dest) throws IOException {
            urls.add(url);
            dest.getParentFile().mkdirs();
            Files.write(dest.toPath(), url.getBytes("UTF-8"));
        }
    }

    private static PlannedFile file(String path, String url, String sha1) {
        PlannedFile f = new PlannedFile();
        f.setPath(path);
        f.setName(path.substring(path.lastIndexOf('/') + 1));
        f.setUrl(url);
        f.setSha1(sha1);
        return f;
    }

    private ImportPlan plan(LoaderSpec loader) {
        ImportPlan p = new ImportPlan();
        p.setFormat(PackFormat.MODRINTH);
        p.setName("p");
        p.setMinecraftVersion("1.20.1");
        p.setLoader(loader);
        return p;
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

    private static String sha1Of(String text) throws Exception {
        File f = File.createTempFile("hash", ".tmp");
        try {
            Files.write(f.toPath(), text.getBytes("UTF-8"));
            return FileHashes.sha1(f);
        } finally {
            f.delete();
        }
    }

    @Test
    public void sideFilterKeepsServerModsDropsClientOnlyAndFlagsUnknown() {
        ImportPlan p = plan(null);
        PlannedFile flagged = file("mods/flagged.jar", "u1", "aa");
        flagged.setServerUnsupported(true);
        p.getDownloads().add(flagged);
        p.getDownloads().add(file("mods/sodium.jar", "u2", "BB"));
        p.getDownloads().add(file("mods/lib.jar", "u3", "cc"));
        p.getDownloads().add(file("mods/mystery.jar", "u4", "dd"));
        p.getDownloads().add(file("resourcepacks/pack.zip", "u5", "ee"));
        p.getDownloads().add(file("config/x.toml", "u6", null));
        p.getServerOnly().add(file("mods/serveronly.jar", "u7", "ff"));
        PlannedFile manual = file("mods/hand.jar", null, null);
        manual.setNote("blocked");
        p.getManual().add(manual);
        Map<String, String> sides = new HashMap<>();
        sides.put("bb", "unsupported");
        sides.put("cc", "required");
        sides.put("ff", "required");

        ServerModFilter.Result r = ServerModFilter.filter(p, sides);

        assertEquals(Arrays.asList("mods/flagged.jar", "mods/sodium.jar", "resourcepacks/pack.zip"), r.getClientOnly());
        assertEquals(Arrays.asList("mods/lib.jar", "mods/mystery.jar", "config/x.toml", "mods/serveronly.jar"),
                paths(r.getInclude()));
        assertEquals(Arrays.asList("mods/mystery.jar"), r.getUnknown());
        assertEquals(1, r.getMissing().size());
        assertTrue(r.getMissing().get(0).startsWith("hand.jar"));
        assertTrue(ServerModFilter.hashesToLookUp(p).containsAll(Arrays.asList("bb", "cc", "dd", "ff")));
        assertFalse(ServerModFilter.hashesToLookUp(p).contains("aa"));
    }

    private static List<String> paths(List<PlannedFile> files) {
        List<String> out = new ArrayList<>();
        for (PlannedFile f : files) {
            out.add(f.getPath());
        }
        return out;
    }

    @Test
    public void overrideFilterDropsClientStuffAndClientOverrides() {
        assertEquals("config/a.toml", ServerOverrides.map("overrides/config/a.toml", "overrides"));
        assertNull(ServerOverrides.map("client-overrides/config/a.toml", "overrides"));
        assertNull(ServerOverrides.map("overrides/resourcepacks/x.zip", "overrides"));
        assertNull(ServerOverrides.map("overrides/shaderpacks/x.zip", "overrides"));
        assertNull(ServerOverrides.map("overrides/options.txt", "overrides"));
        assertNull(ServerOverrides.map("overrides/optionsof.txt", "overrides"));
        assertNull(ServerOverrides.map("overrides/servers.dat", "overrides"));
        assertNull(ServerOverrides.map("overrides/", "overrides"));
        assertEquals("config/options.txt", ServerOverrides.map("overrides/config/options.txt", "overrides"));
        assertEquals(Arrays.asList("overrides", "server-overrides"), ServerOverrides.dirsFor(plan(null)));
        ImportPlan cf = plan(null);
        cf.setFormat(PackFormat.CURSEFORGE);
        cf.getOverrideDirs().add("overrides");
        assertEquals(Arrays.asList("overrides"), ServerOverrides.dirsFor(cf));
    }

    @Test
    public void overridesZipSlipIsRejected() throws Exception {
        File z = zip("overrides/ok.txt", "1", "overrides/../../evil.txt", "x");
        File target = new File(tmp.getRoot(), "t");
        try {
            SafeUnzip.extract(z, target, n -> ServerOverrides.map(n, "overrides"), p -> { });
            fail("expected ImportException");
        } catch (ImportException e) {
            assertTrue(e.getMessage().contains("Unsafe path"));
        }
        assertFalse(new File(target, "ok.txt").exists());
        assertFalse(new File(tmp.getRoot(), "evil.txt").exists());
    }

    @Test
    public void fabricCommandAndStableInstallerChoice() throws Exception {
        LoaderSpec l = new LoaderSpec(LoaderSpec.Type.FABRIC, "0.15.11", "1.20.1");
        assertEquals(Arrays.asList("java", "-jar", "fi.jar", "server", "-mcversion", "1.20.1", "-loader", "0.15.11",
                "-downloadMinecraft"), ServerLoaderInstaller.fabricCommand("java", "fi.jar", l));
        assertEquals(Arrays.asList("java", "-jar", "x.jar", "--installServer"), ServerLoaderInstaller.forgeCommand("java", "x.jar"));
        String json = "[{\"url\":\"https://m/1.1.0-beta.jar\",\"stable\":false},{\"url\":\"https://m/1.0.1.jar\",\"stable\":true},"
                + "{\"url\":\"https://m/1.0.0.jar\",\"stable\":true}]";
        assertEquals("https://m/1.0.1.jar", ServerLoaderInstaller.latestStableFabricInstaller(json));
    }

    @Test
    public void buildsFabricServerEndToEndWithFakes() throws Exception {
        ImportPlan p = plan(new LoaderSpec(LoaderSpec.Type.FABRIC, "0.15.11", "1.20.1"));
        String goodHash = sha1Of("https://cdn/good.jar");
        p.getDownloads().add(file("mods/good.jar", "https://cdn/good.jar", goodHash));
        p.getDownloads().add(file("mods/client.jar", "https://cdn/client.jar", "c1"));
        p.getDownloads().add(file("mods/bad.jar", "https://cdn/bad.jar", "deadbeef"));
        File archive = zip("modrinth.index.json", "{}", "overrides/config/a.toml", "a", "overrides/options.txt", "o",
                "client-overrides/config/c.toml", "c", "server-overrides/config/s.toml", "s");
        FakeHttp http = new FakeHttp();
        http.bodies.put(ServerLoaderInstaller.FABRIC_INSTALLERS, "[{\"url\":\"https://meta/fabric-installer-1.0.1.jar\",\"stable\":true}]");
        FakeRunner runner = new FakeRunner();
        SideLookup sides = (Collection<String> h) -> {
            Map<String, String> m = new HashMap<>();
            m.put("c1", "unsupported");
            m.put(goodHash, "required");
            return m;
        };
        File target = new File(tmp.getRoot(), "server");

        ServerSetupOutcome o = new ServerBuilder(p, archive, target, "java", false, runner, http, sides).run();

        assertTrue(o.getError(), o.isOk());
        assertEquals(Arrays.asList("java", "-jar", "fabric-installer-1.0.1.jar", "server", "-mcversion", "1.20.1",
                "-loader", "0.15.11", "-downloadMinecraft"), runner.commands.get(0));
        assertTrue(new File(target, "mods/good.jar").isFile());
        assertFalse(new File(target, "mods/client.jar").exists());
        assertFalse("sha1 mismatch must delete the file", new File(target, "mods/bad.jar").exists());
        assertTrue(new File(target, "config/a.toml").isFile());
        assertTrue(new File(target, "config/s.toml").isFile());
        assertFalse(new File(target, "config/c.toml").exists());
        assertFalse(new File(target, "options.txt").exists());
        assertTrue(new File(target, "run.sh").canExecute());
        assertTrue(new String(Files.readAllBytes(new File(target, "run.sh").toPath())).contains("fabric-server-launch.jar nogui"));
        assertTrue(new File(target, "server.properties").isFile());
        assertFalse(new File(target, "eula.txt").exists());
        String report = o.render();
        assertTrue(report, report.contains("built from the modpack (unofficial)"));
        assertTrue(report, report.contains("1 included, 1 skipped (client-only), 1 side unknown, 1 missing"));
        assertTrue(report, report.contains("- mods/client.jar"));
        assertTrue(report, report.contains("mods/bad.jar (download failed its SHA-1 check)"));
        assertTrue(report, report.contains("Fabric 0.15.11"));
    }

    @Test
    public void lookupFailureKeepsEverythingAndSaysSo() throws Exception {
        ImportPlan p = plan(null);
        p.getDownloads().add(file("mods/a.jar", "https://cdn/a.jar", sha1Of("https://cdn/a.jar")));
        SideLookup broken = h -> {
            throw new IOException("offline");
        };
        File target = new File(tmp.getRoot(), "s");
        ServerSetupOutcome o = new ServerBuilder(p, null, target, "java", true, new FakeRunner(), new FakeHttp(), broken).run();
        assertTrue(o.getError(), o.isOk());
        assertTrue(new File(target, "mods/a.jar").isFile());
        assertTrue(o.render().contains("side lookup failed (offline)"));
        assertTrue(o.render().contains("1 side unknown"));
        assertTrue(new File(target, "eula.txt").isFile());
    }

    @Test
    public void unverifiableDownloadsAreNotInstalledAndListed() throws Exception {
        ImportPlan p = plan(null);
        p.getDownloads().add(file("mods/nohash.jar", "https://cdn/nohash.jar", null));
        p.getDownloads().add(file("mods/http.jar", "http://cdn/http.jar", sha1Of("http://cdn/http.jar")));
        FakeHttp http = new FakeHttp();
        File target = new File(tmp.getRoot(), "u");
        ServerSetupOutcome o = new ServerBuilder(p, null, target, "java", true, new FakeRunner(), http,
                h -> new HashMap<String, String>()).run();
        assertTrue(o.getError(), o.isOk());
        assertTrue("nothing may be fetched", http.urls.isEmpty());
        assertFalse(new File(target, "mods/nohash.jar").exists());
        assertFalse(new File(target, "mods/http.jar").exists());
        String report = o.render();
        assertTrue(report, report.contains("mods/nohash.jar (not installed: no checksum - add by hand)"));
        assertTrue(report, report.contains("mods/http.jar (not installed: not https - add by hand)"));
    }

    @Test
    public void loaderInstallerMustBeHttps() throws Exception {
        LoaderSpec forge = new LoaderSpec(LoaderSpec.Type.FORGE, "47.2.0", "1.20.1");
        assertTrue(forge.getDownloadUrl().startsWith("https://"));
        LoaderSpec neo = new LoaderSpec(LoaderSpec.Type.NEOFORGE, "21.1.1", "1.21.1");
        assertTrue(neo.getDownloadUrl().startsWith("https://"));
        FakeHttp http = new FakeHttp();
        http.bodies.put(ServerLoaderInstaller.FABRIC_INSTALLERS, "[{\"url\":\"http://m/i.jar\",\"stable\":true}]");
        try {
            new ServerLoaderInstaller(http, new FakeRunner(), "java")
                    .install(new LoaderSpec(LoaderSpec.Type.FABRIC, "0.15.11", "1.20.1"), tmp.newFolder("ins"));
            fail("expected IOException");
        } catch (IOException e) {
            assertTrue(e.getMessage(), e.getMessage().contains("no stable installer"));
        }
        assertTrue(http.urls.isEmpty());
    }

    @Test
    public void quiltIsSkippedWithoutError() throws Exception {
        File target = new File(tmp.getRoot(), "q");
        ServerSetupOutcome o = new ServerBuilder(plan(new LoaderSpec(LoaderSpec.Type.QUILT, "0.20", "1.20.1")), null, target, "java",
                true, new FakeRunner(), new FakeHttp(), h -> new HashMap<String, String>()).run();
        assertTrue(o.isOk());
        assertTrue(o.render().contains("Quilt servers are not supported"));
        assertFalse(target.exists());
    }

    @Test
    public void nonEmptyTargetIsRefused() throws Exception {
        File target = tmp.newFolder("full");
        Files.write(new File(target, "world").toPath(), "w".getBytes("UTF-8"));
        FakeRunner runner = new FakeRunner();
        ServerSetupOutcome o = new ServerBuilder(plan(null), null, target, "java", true, runner, new FakeHttp(),
                h -> new HashMap<String, String>()).run();
        assertFalse(o.isOk());
        assertTrue(o.getError().contains("not empty"));
    }

    @Test
    public void modrinthResponsesParse() throws Exception {
        ObjectMapper m = new ObjectMapper();
        Map<String, String> ids = ModrinthLookup.projectIds(m.readTree("{\"ABC\":{\"project_id\":\"P1\"},\"def\":{\"project_id\":\"P2\"}}"));
        assertEquals("P1", ids.get("abc"));
        Map<String, String> sides = ModrinthLookup.parseServerSides(m.readTree(
                "[{\"id\":\"P1\",\"client_side\":\"required\",\"server_side\":\"unsupported\"},{\"id\":\"P2\",\"server_side\":\"optional\"}]"));
        assertEquals("unsupported", sides.get("P1"));
        assertEquals("optional", sides.get("P2"));
    }

    @Test
    public void modrinthParserKeepsServerFlagAndServerOnlyFiles() throws Exception {
        String json = "{\"formatVersion\":1,\"name\":\"n\",\"versionId\":\"1\",\"dependencies\":{\"minecraft\":\"1.20.1\"},\"files\":["
                + "{\"path\":\"mods/s.jar\",\"hashes\":{\"sha1\":\"a\"},\"env\":{\"client\":\"required\",\"server\":\"unsupported\"},\"downloads\":[\"https://x/s.jar\"]},"
                + "{\"path\":\"mods/o.jar\",\"hashes\":{\"sha1\":\"b\"},\"env\":{\"client\":\"unsupported\",\"server\":\"required\"},\"downloads\":[\"https://x/o.jar\"]}]}";
        ImportPlan p = ManifestParser.parse(json);
        assertEquals(1, p.getDownloads().size());
        assertTrue(p.getDownloads().get(0).isServerUnsupported());
        assertEquals(1, p.getServerOnly().size());
        assertEquals("mods/o.jar", p.getServerOnly().get(0).getPath());
        assertEquals(1, p.getSkipped().size());
    }
}
