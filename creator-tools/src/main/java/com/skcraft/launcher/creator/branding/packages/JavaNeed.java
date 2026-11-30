package com.skcraft.launcher.creator.branding.packages;

import com.skcraft.launcher.creator.branding.BrandingException;
import com.skcraft.launcher.model.minecraft.JavaVersion;
import lombok.Value;

import java.util.List;

/** The Java a package must carry: Mojang's component name and its major version. Pure. */
@Value
public class JavaNeed {

    String component;
    int majorVersion;

    /**
     * Pick the Java that runs every given version: the one with the highest major version.
     *
     * @param versions the {@code javaVersion} of each pack's Minecraft version; null entries are ignored
     * @return the highest need
     * @throws BrandingException if no version names a Java
     */
    public static JavaNeed highest(List<JavaVersion> versions) throws BrandingException {
        JavaNeed best = null;
        for (JavaVersion v : versions) {
            if (v == null || v.getComponent() == null || v.getComponent().isEmpty() || v.getMajorVersion() <= 0) {
                continue;
            }
            if (best == null || v.getMajorVersion() > best.majorVersion) {
                best = new JavaNeed(v.getComponent(), v.getMajorVersion());
            }
        }
        if (best == null) {
            throw new BrandingException("Cannot tell which Java the modpacks need (no Minecraft version found "
                    + "with a Java requirement). Add a pack with a Minecraft version first.");
        }
        return best;
    }
}
