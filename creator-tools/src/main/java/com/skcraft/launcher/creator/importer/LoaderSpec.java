package com.skcraft.launcher.creator.importer;

import lombok.Value;

import java.util.Locale;

/**
 * A mod loader (type and version) that a pack requires, and where its loader jar lives.
 */
@Value
public class LoaderSpec {

    /** Loader families the SKCraft builder understands. */
    public enum Type {
        FORGE("Forge"), NEOFORGE("NeoForge"), FABRIC("Fabric"), QUILT("Quilt");

        private final String label;

        Type(String label) {
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    Type type;
    String version;
    String minecraftVersion;

    /**
     * Maps a loader name as used by CurseForge ("forge") or Modrinth ("fabric-loader") to a type.
     *
     * @param name the loader name
     * @return the type
     * @throws ImportException if the loader is not supported
     */
    public static Type typeOf(String name) throws ImportException {
        switch (name.toLowerCase(Locale.ROOT)) {
            case "forge": return Type.FORGE;
            case "neoforge": return Type.NEOFORGE;
            case "fabric":
            case "fabric-loader": return Type.FABRIC;
            case "quilt":
            case "quilt-loader": return Type.QUILT;
            default: throw new ImportException("Unsupported mod loader '" + name + "'. Supported: Forge, NeoForge, Fabric, Quilt.");
        }
    }

    /**
     * Gets the URL of the jar that SKCraft's builder can process into this loader.
     *
     * @return the download URL
     */
    public String getDownloadUrl() {
        String v = version;
        switch (type) {
            case FORGE:
                String fv = minecraftVersion + "-" + v;
                return "https://maven.minecraftforge.net/net/minecraftforge/forge/" + fv + "/forge-" + fv + "-installer.jar";
            case NEOFORGE:
                return "https://maven.neoforged.net/releases/net/neoforged/neoforge/" + v + "/neoforge-" + v + "-installer.jar";
            case FABRIC:
                return "https://maven.fabricmc.net/net/fabricmc/fabric-loader/" + v + "/fabric-loader-" + v + ".jar";
            default:
                return "https://maven.quiltmc.org/repository/release/org/quiltmc/quilt-loader/" + v + "/quilt-loader-" + v + ".jar";
        }
    }

    /**
     * Gets the file name to save the loader jar under.
     *
     * @return the file name
     */
    public String getFileName() {
        String url = getDownloadUrl();
        return url.substring(url.lastIndexOf('/') + 1);
    }

    @Override
    public String toString() {
        return type + " " + version;
    }
}
