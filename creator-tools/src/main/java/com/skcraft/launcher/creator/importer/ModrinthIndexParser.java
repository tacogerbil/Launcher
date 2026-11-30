package com.skcraft.launcher.creator.importer;

import com.fasterxml.jackson.databind.JsonNode;

import java.util.Iterator;
import java.util.Map;

/**
 * Parses a Modrinth modrinth.index.json.
 */
final class ModrinthIndexParser {

    private static final String[] LOADER_KEYS = {"forge", "neoforge", "fabric-loader", "quilt-loader"};

    private ModrinthIndexParser() {
    }

    static ImportPlan parse(JsonNode root) throws ImportException {
        ImportPlan plan = new ImportPlan();
        plan.setFormat(PackFormat.MODRINTH);
        plan.setName(ManifestParser.text(root, "name"));
        plan.setVersion(ManifestParser.optText(root, "versionId"));

        JsonNode deps = root.get("dependencies");
        plan.setMinecraftVersion(ManifestParser.text(deps, "minecraft"));
        plan.setLoader(parseLoader(deps, plan.getMinecraftVersion()));

        plan.getOverrideDirs().add("overrides");
        plan.getOverrideDirs().add("client-overrides");

        JsonNode files = root.get("files");
        if (!files.isArray()) {
            throw new ImportException("Index 'files' is not a list.");
        }
        for (JsonNode file : files) {
            addFile(plan, file);
        }
        plan.setManifestFileCount(files.size());
        return plan;
    }

    private static LoaderSpec parseLoader(JsonNode deps, String mcVersion) throws ImportException {
        LoaderSpec found = null;
        for (String key : LOADER_KEYS) {
            if (deps.has(key)) {
                found = new LoaderSpec(LoaderSpec.typeOf(key), ManifestParser.text(deps, key), mcVersion);
            }
        }
        Iterator<Map.Entry<String, JsonNode>> it = deps.fields();
        while (it.hasNext()) {
            String key = it.next().getKey();
            if (!key.equals("minecraft") && !isLoaderKey(key)) {
                throw new ImportException("Unsupported dependency '" + key + "' in the Modrinth index.");
            }
        }
        return found;
    }

    private static boolean isLoaderKey(String key) {
        for (String k : LOADER_KEYS) {
            if (k.equals(key)) {
                return true;
            }
        }
        return false;
    }

    private static void addFile(ImportPlan plan, JsonNode file) throws ImportException {
        String path = PackPaths.safeRelative(ManifestParser.optText(file, "path"));
        boolean clientUnsupported = "unsupported".equals(file.path("env").path("client").asText());
        PlannedFile planned = new PlannedFile();
        planned.setPath(path);
        planned.setName(path.substring(path.lastIndexOf('/') + 1));
        planned.setSha1(file.path("hashes").path("sha1").asText(null));
        planned.setSource("Modrinth");
        planned.setRequired(!"optional".equals(file.path("env").path("client").asText()));
        planned.setServerUnsupported("unsupported".equals(file.path("env").path("server").asText()));

        JsonNode downloads = file.path("downloads");
        if (downloads.size() > 0) {
            planned.setUrl(PackPaths.safeUrl(downloads.get(0).asText()));
        }
        if (clientUnsupported) {
            plan.getSkipped().add(path + " (not for clients)");
            if (planned.getUrl() != null) {
                plan.getServerOnly().add(planned);
            }
        } else if (planned.getUrl() == null) {
            planned.setNote("no download URL in the index");
            plan.getManual().add(planned);
        } else {
            plan.getDownloads().add(planned);
        }
    }
}
