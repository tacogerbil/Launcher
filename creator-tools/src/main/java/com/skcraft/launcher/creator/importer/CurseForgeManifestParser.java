package com.skcraft.launcher.creator.importer;

import com.fasterxml.jackson.databind.JsonNode;

/**
 * Parses a CurseForge pack manifest.json.
 */
final class CurseForgeManifestParser {

    private CurseForgeManifestParser() {
    }

    static ImportPlan parse(JsonNode root) throws ImportException {
        ImportPlan plan = new ImportPlan();
        plan.setFormat(PackFormat.CURSEFORGE);
        plan.setName(ManifestParser.text(root, "name"));
        plan.setVersion(ManifestParser.optText(root, "version"));

        JsonNode minecraft = root.get("minecraft");
        plan.setMinecraftVersion(ManifestParser.text(minecraft, "version"));
        plan.setLoader(parseLoader(minecraft, plan.getMinecraftVersion()));

        String overrides = ManifestParser.optText(root, "overrides");
        if (!overrides.isEmpty()) {
            plan.getOverrideDirs().add(PackPaths.safeRelative(overrides));
        }

        JsonNode files = root.get("files");
        if (!files.isArray()) {
            throw new ImportException("Manifest 'files' is not a list.");
        }
        for (JsonNode file : files) {
            if (!file.path("projectID").canConvertToLong() || !file.path("fileID").canConvertToLong()) {
                throw new ImportException("Manifest has a file entry without projectID/fileID.");
            }
            plan.getCurseRefs().add(new CurseRef(file.get("projectID").asLong(), file.get("fileID").asLong(),
                    file.path("required").asBoolean(true)));
        }
        plan.setManifestFileCount(plan.getCurseRefs().size());
        return plan;
    }

    private static LoaderSpec parseLoader(JsonNode minecraft, String mcVersion) throws ImportException {
        JsonNode loaders = minecraft.path("modLoaders");
        JsonNode chosen = null;
        for (JsonNode loader : loaders) {
            if (chosen == null || loader.path("primary").asBoolean(false)) {
                chosen = loader;
            }
        }
        if (chosen == null) {
            return null;
        }
        String id = ManifestParser.text(chosen, "id");
        int dash = id.indexOf('-');
        if (dash <= 0 || dash == id.length() - 1) {
            throw new ImportException("Cannot understand mod loader id '" + id + "'.");
        }
        return new LoaderSpec(LoaderSpec.typeOf(id.substring(0, dash)), id.substring(dash + 1), mcVersion);
    }
}
