package com.skcraft.launcher.creator.branding;

import org.junit.Test;

import java.io.StringReader;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Properties;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class PropertiesPatcherTest {
    private static final Edition MAIN = new Edition(LauncherStyle.FANCY, true);


    @Test
    public void replacesExistingKeepsCommentsAndOthers() {
        Map<String, String> values = new LinkedHashMap<>();
        values.put("a", "new");
        String out = PropertiesPatcher.setValues("# c\na=old\nb=keep\n", values);
        assertEquals("# c\na=new\nb=keep\n", out);
    }

    @Test
    public void appendsMissingKey() {
        Map<String, String> values = new LinkedHashMap<>();
        values.put("z", "1");
        assertEquals("a=1\nz=1\n", PropertiesPatcher.setValues("a=1", values));
    }

    @Test
    public void escapedValuesRoundTripThroughProperties() throws Exception {
        Map<String, String> values = new LinkedHashMap<>();
        values.put("k", "C:\\dir \u00e9\u2019 {0} %s");
        String text = PropertiesPatcher.setValues("k=x\n", values);
        assertTrue(text.matches("(?s)\\A\\p{ASCII}*\\z"));
        Properties p = new Properties();
        p.load(new StringReader(text));
        assertEquals("C:\\dir \u00e9\u2019 {0} %s", p.getProperty("k"));
    }

    @Test
    public void percentInUploadUrlSurvivesLauncherStringFormat() throws Exception {
        BrandingProfile profile = BrandingPlan.validate(profileOf("Aj's Pack"));
        String upload = "https://e.com/My%20Pack/_upload";
        byte[] edited = BrandingPlan.launcherEdits(profile, MAIN, upload, "packages.php", "1.0", names(), noOverrides())
                .get(BrandingPlan.LAUNCHER_PROPERTIES).apply("newsUrl=x\n".getBytes());
        Properties p = new Properties();
        p.load(new java.io.ByteArrayInputStream(edited));
        assertEquals("https://e.com/My%20Pack/_upload/news.html?version=1.2",
                String.format(p.getProperty("newsUrl"), "1.2"));
    }

    @Test
    public void messageFormatTitleKeepsApostropheAndVersion() throws Exception {
        BrandingProfile profile = BrandingPlan.validate(profileOf("Aj's Pack"));
        byte[] edited = BrandingPlan.launcherEdits(profile, MAIN, "http://x", "packages.php", "1.0", names(), noOverrides())
                .get(BrandingPlan.LAUNCHER_LANG).apply("launcher.title=x\n".getBytes());
        Properties p = new Properties();
        p.load(new java.io.ByteArrayInputStream(edited));
        assertEquals("Aj\u2019s Pack (v2.0)", new java.text.MessageFormat(p.getProperty("launcher.title"))
                .format(new Object[] {"2.0"}));
    }

    @Test
    public void selfUpdateAndListUrlsPointAtUploadFolder() throws Exception {
        BrandingProfile profile = BrandingPlan.validate(profileOf("Pack"));
        byte[] edited = BrandingPlan.launcherEdits(profile, MAIN, "http://x/up", "packages.json", "1.0", names(), noOverrides())
                .get(BrandingPlan.LAUNCHER_PROPERTIES).apply("a=b\n".getBytes());
        Properties p = new Properties();
        p.load(new java.io.ByteArrayInputStream(edited));
        assertEquals("http://x/up/latest.json", p.getProperty("selfUpdateUrl"));
        assertEquals("http://x/up/packages.json?key=%s", p.getProperty("packageListUrl"));
        assertEquals("1.0", p.getProperty("version"));
    }

    private static BrandingProfile profileOf(String display) {
        BrandingProfile p = BrandingProfile.defaultsFor("Pack");
        p.setDisplayName(display);
        return p;
    }

    private static java.util.Set<String> names() {
        return new java.util.HashSet<>();
    }

    private static Map<String, byte[]> noOverrides() {
        return new LinkedHashMap<>();
    }
}
