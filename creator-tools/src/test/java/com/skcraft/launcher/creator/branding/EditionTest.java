package com.skcraft.launcher.creator.branding;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.UnaryOperator;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class EditionTest {

    private static BrandingProfile both(LauncherStyle main) throws BrandingException {
        BrandingProfile p = BrandingProfile.defaultsFor("Pack");
        p.setStyles(Arrays.asList(LauncherStyle.FANCY, LauncherStyle.CLASSIC));
        p.setMainStyle(main);
        return BrandingPlan.validate(p);
    }

    @Test
    public void mainEditionKeepsPlainNames() {
        Edition main = new Edition(LauncherStyle.FANCY, true);
        assertEquals("Pack.jar", main.launcherJarName("Pack"));
        assertEquals("Pack-bootstrap.jar", main.bootstrapJarName("Pack"));
        assertEquals("latest.json", main.latestFileName());
        assertEquals("My Pack", main.homeName("My Pack"));
    }

    @Test
    public void packageBaseNameFollowsEdition() {
        assertEquals("Pack", new Edition(LauncherStyle.FANCY, true).baseName("Pack"));
        assertEquals("Pack-classic", new Edition(LauncherStyle.CLASSIC, false).baseName("Pack"));
    }

    @Test
    public void otherEditionsAreSuffixed() {
        Edition other = new Edition(LauncherStyle.CLASSIC, false);
        assertEquals("Pack-classic.jar", other.launcherJarName("Pack"));
        assertEquals("Pack-classic-bootstrap.jar", other.bootstrapJarName("Pack"));
        assertEquals("latest-classic.json", other.latestFileName());
        assertEquals("My Pack-classic", other.homeName("My Pack"));
    }

    @Test
    public void mainComesFirstAndOnlyTickedStylesBuild() throws Exception {
        List<Edition> editions = Edition.of(both(LauncherStyle.CLASSIC));
        assertEquals(2, editions.size());
        assertEquals(LauncherStyle.CLASSIC, editions.get(0).getStyle());
        assertTrue(editions.get(0).isMain());
        assertEquals(LauncherStyle.FANCY, editions.get(1).getStyle());
        assertEquals(1, Edition.of(BrandingProfile.defaultsFor("Pack")).size());
    }

    @Test
    public void perEditionUrlsAndHomeFolder() throws Exception {
        BrandingProfile p = both(LauncherStyle.FANCY);
        Edition other = new Edition(LauncherStyle.CLASSIC, false);
        Map<String, UnaryOperator<byte[]>> boot = BrandingPlan.bootstrapEdits(p, other, "http://x/u",
                Collections.<String>emptySet(), new HashMap<String, byte[]>());
        String props = new String(boot.get(BrandingPlan.BOOTSTRAP_PROPERTIES).apply(new byte[0]));
        assertTrue(props, props.contains("latestUrl=http://x/u/latest-classic.json"));
        assertTrue(props, props.contains("homeFolderWindows=Pack-classic"));
        assertTrue(props, props.contains("homeFolderLinux=pack_classic"));
        assertTrue(props, props.contains("homeFolder=.packclassic"));
        Map<String, UnaryOperator<byte[]>> launcher = BrandingPlan.launcherEdits(p, other, "http://x/u",
                "packages.php", "1", Collections.<String>emptySet(), new HashMap<String, byte[]>());
        String lp = new String(launcher.get(BrandingPlan.LAUNCHER_PROPERTIES).apply(new byte[0]));
        assertTrue(lp, lp.contains("selfUpdateUrl=http://x/u/latest-classic.json"));
        assertTrue(lp, lp.contains("launcherShortname=Pack"));
    }
}
