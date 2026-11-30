package com.skcraft.launcher.creator.branding.packages;

import com.skcraft.launcher.creator.branding.BrandingException;
import com.skcraft.launcher.model.minecraft.JavaVersion;
import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;

import static org.junit.Assert.assertEquals;

public class JavaNeedTest {

    private static JavaVersion jv(String component, int major) {
        JavaVersion v = new JavaVersion();
        v.setComponent(component);
        v.setMajorVersion(major);
        return v;
    }

    @Test
    public void highestMajorWins() throws Exception {
        JavaNeed need = JavaNeed.highest(Arrays.asList(jv("java-runtime-beta", 17), jv("java-runtime-delta", 21),
                null, jv("jre-legacy", 8)));
        assertEquals(new JavaNeed("java-runtime-delta", 21), need);
    }

    @Test(expected = BrandingException.class)
    public void noJavaInfoIsAClearError() throws Exception {
        JavaNeed.highest(Collections.<JavaVersion>emptyList());
    }

    @Test(expected = BrandingException.class)
    public void entriesWithoutAComponentAreIgnored() throws Exception {
        JavaNeed.highest(Arrays.asList(jv("", 17), jv(null, 21)));
    }
}
