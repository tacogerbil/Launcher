package com.skcraft.launcher.creator.branding;

import org.junit.Test;

import java.io.File;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.fail;

public class BrandingUrlsTest {

    @Test
    public void derivesPublicUrlFromPathUnderWebRoot() throws Exception {
        String url = BrandingUrls.publicUrl("https://example.com/", new File("/web"),
                new File("/web/MC/modpacks/Cobblemon/_upload"));
        assertEquals("https://example.com/MC/modpacks/Cobblemon/_upload", url);
    }

    @Test
    public void encodesSpacesAndPercent() throws Exception {
        String url = BrandingUrls.publicUrl("https://example.com", new File("/web"), new File("/web/My Pack/100%/_upload"));
        assertEquals("https://example.com/My%20Pack/100%25/_upload", url);
    }

    @Test
    public void rejectsPathOutsideWebRoot() {
        try {
            BrandingUrls.publicUrl("https://example.com", new File("/web"), new File("/elsewhere/_upload"));
            fail();
        } catch (BrandingException expected) {
            // ok
        }
    }

    @Test
    public void profileUploadUrlWinsOverDerived() throws Exception {
        BrandingProfile profile = new BrandingProfile();
        profile.setUploadUrl("http://other.example/up/");
        assertEquals("http://other.example/up",
                BrandingUrls.uploadUrl(profile, new BrandingSettings(), new File("/anywhere")));
    }

    @Test
    public void siteOfKeepsSchemeHostAndPort() {
        assertEquals("https://a.b:8080", BrandingUrls.siteOf("https://a.b:8080/x/y.html"));
        assertEquals("", BrandingUrls.siteOf("not a url"));
    }
}
