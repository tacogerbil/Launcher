package com.skcraft.launcher.creator.branding;

import org.junit.Test;

import java.io.ByteArrayInputStream;
import java.util.Collections;
import java.util.Properties;

import static org.junit.Assert.assertEquals;

public class BrandingPlanNewsTest {

    private static Properties launcherProps(String uploadUrl) throws Exception {
        BrandingProfile profile = BrandingPlan.validate(BrandingProfile.defaultsFor("Pack"));
        byte[] edited = BrandingPlan.launcherEdits(profile, new Edition(LauncherStyle.FANCY, true), uploadUrl,
                "packages.php", "1.0", Collections.<String>emptySet(), Collections.<String, byte[]>emptyMap())
                .get(BrandingPlan.LAUNCHER_PROPERTIES).apply("newsUrl=x\n".getBytes());
        Properties p = new Properties();
        p.load(new ByteArrayInputStream(edited));
        return p;
    }

    @Test
    public void writesNewsMarkdownUrlNextToNewsUrl() throws Exception {
        Properties p = launcherProps("https://e.com/up");
        assertEquals("https://e.com/up/news.md?version=2.0", String.format(p.getProperty("newsMarkdownUrl"), "2.0"));
        assertEquals("https://e.com/up/news.html?version=2.0", String.format(p.getProperty("newsUrl"), "2.0"));
    }

    @Test
    public void percentInUploadUrlIsDoubledSoStringFormatKeepsIt() throws Exception {
        Properties p = launcherProps("https://e.com/My%20Pack/_upload");
        assertEquals("https://e.com/My%20Pack/_upload/news.md?version=1.2",
                String.format(p.getProperty("newsMarkdownUrl"), "1.2"));
    }
}
