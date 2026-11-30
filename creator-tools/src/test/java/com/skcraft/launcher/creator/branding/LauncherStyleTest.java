package com.skcraft.launcher.creator.branding;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class LauncherStyleTest {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    @Test
    public void registryEntriesAreComplete() {
        for (LauncherStyle style : LauncherStyle.values()) {
            assertFalse(style.getId().isEmpty());
            assertFalse(style.getLabel().isEmpty());
            assertTrue(style.getTemplateResource().endsWith(".bin"));
            assertFalse(style.getImageSlots().isEmpty());
        }
    }

    @Test
    public void idsAndTemplatesAreUnique() {
        LauncherStyle[] all = LauncherStyle.values();
        for (int i = 0; i < all.length; i++) {
            for (int j = i + 1; j < all.length; j++) {
                assertFalse(all[i].getId().equals(all[j].getId()));
                assertFalse(all[i].getTemplateResource().equals(all[j].getTemplateResource()));
            }
        }
    }

    @Test
    public void defaultIsFancyOnly() {
        assertEquals(LauncherStyle.FANCY, LauncherStyle.DEFAULT);
        BrandingProfile p = BrandingProfile.defaultsFor("Pack");
        assertEquals(Collections.singletonList(LauncherStyle.FANCY), p.getStyles());
        assertEquals(LauncherStyle.FANCY, p.getMainStyle());
    }

    @Test
    public void oldProfileWithoutStylesLoadsAsFancy() throws Exception {
        BrandingProfile p = MAPPER.readValue("{\"displayName\":\"Old\",\"jarName\":\"old\"}", BrandingProfile.class);
        assertEquals(Collections.singletonList(LauncherStyle.FANCY), p.getStyles());
        assertEquals(LauncherStyle.FANCY, p.getMainStyle());
        BrandingProfile bad = MAPPER.readValue("{\"styles\":[],\"mainStyle\":null}", BrandingProfile.class);
        assertEquals(Collections.singletonList(LauncherStyle.FANCY), bad.getStyles());
        assertEquals(LauncherStyle.FANCY, bad.getMainStyle());
    }

    @Test
    public void stylesRoundTripThroughJson() throws Exception {
        BrandingProfile p = new BrandingProfile();
        p.setStyles(Arrays.asList(LauncherStyle.CLASSIC, LauncherStyle.FANCY, LauncherStyle.CLASSIC));
        p.setMainStyle(LauncherStyle.CLASSIC);
        String json = MAPPER.writeValueAsString(p);
        assertTrue(json.contains("\"styles\":[\"classic\",\"fancy\"]"));
        BrandingProfile back = MAPPER.readValue(json, BrandingProfile.class);
        assertEquals(p.getStyles(), back.getStyles());
        assertEquals(LauncherStyle.CLASSIC, back.getMainStyle());
    }

    @Test(expected = BrandingException.class)
    public void mainStyleMustBeTicked() throws Exception {
        BrandingProfile p = BrandingProfile.defaultsFor("Pack");
        p.setStyles(Collections.singletonList(LauncherStyle.CLASSIC));
        BrandingPlan.validate(p);
    }

    @Test
    public void slotsAreFilteredPerStyle() {
        assertTrue(LauncherStyle.FANCY.supportsImage("launcher_bg.jpg"));
        assertFalse(LauncherStyle.CLASSIC.supportsImage("launcher_bg.jpg"));
        assertTrue(LauncherStyle.CLASSIC.supportsImage("icon.png"));
        List<String> all = LauncherStyle.allImageSlots();
        assertTrue(all.contains("launcher_bg.jpg"));
        assertEquals(all.size(), new java.util.HashSet<>(all).size());
    }

    @Test
    public void bootstrapLauncherClassFollowsStyle() throws Exception {
        BrandingProfile p = BrandingPlan.validate(BrandingProfile.defaultsFor("Pack"));
        byte[] out = BrandingPlan.bootstrapEdits(p, new Edition(LauncherStyle.CLASSIC, false), "http://x/u",
                Collections.<String>emptySet(), new HashMap<String, byte[]>()).get(BrandingPlan.BOOTSTRAP_PROPERTIES)
                .apply("launcherClass=old\n".getBytes());
        assertTrue(new String(out).contains("launcherClass=com.skcraft.launcher.Launcher"));
    }

    @Test
    public void overridesOnlyApplyWhenTemplateHasTheFile() {
        java.util.Set<String> entries = new java.util.HashSet<>(java.util.Arrays.asList(
                "com/skcraft/launcher/icon.png", "com/skcraft/launcher/launcher.properties",
                "com/skcraft/launcher/lang/Launcher.properties"));
        java.util.Map<String, byte[]> overrides = new java.util.HashMap<>();
        overrides.put("icon.png", new byte[] {1});
        overrides.put("launcher_bg.jpg", new byte[] {2});
        java.util.Set<String> keys = BrandingPlan.launcherEdits(BrandingProfile.defaultsFor("P"), new Edition(LauncherStyle.FANCY, true), "http://x",
                "packages.php", "1", entries, overrides).keySet();
        assertTrue(keys.contains("com/skcraft/launcher/icon.png"));
        assertFalse(keys.contains("com/skcraft/launcher/launcher_bg.jpg"));
    }
}
