package com.skcraft.launcher.creator.importer;

/**
 * The supported third-party modpack formats.
 */
public enum PackFormat {
    CURSEFORGE("CurseForge"),
    MODRINTH("Modrinth");

    private final String label;

    PackFormat(String label) {
        this.label = label;
    }

    @Override
    public String toString() {
        return label;
    }
}
