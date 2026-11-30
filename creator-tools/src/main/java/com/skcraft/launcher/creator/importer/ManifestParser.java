package com.skcraft.launcher.creator.importer;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.IOException;

/**
 * Detects the pack format from manifest JSON and parses it into an {@link ImportPlan}. Pure: no I/O besides the JSON text.
 */
public final class ManifestParser {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private ManifestParser() {
    }

    /**
     * Guesses the format of a manifest document by its content.
     *
     * @param root the parsed JSON
     * @return the format, or null if it matches neither
     */
    public static PackFormat detect(JsonNode root) {
        if (root.has("formatVersion") && root.has("dependencies") && root.has("files")) {
            return PackFormat.MODRINTH;
        }
        if (root.has("minecraft") && root.has("files")) {
            return PackFormat.CURSEFORGE;
        }
        return null;
    }

    /**
     * Parses manifest JSON text of either format.
     *
     * @param json the manifest text
     * @return the plan
     * @throws ImportException if the text is not a valid supported manifest
     */
    public static ImportPlan parse(String json) throws ImportException {
        JsonNode root;
        try {
            root = MAPPER.readTree(json);
        } catch (IOException e) {
            throw new ImportException("The manifest is not valid JSON: " + e.getMessage(), e);
        }
        if (root == null || !root.isObject()) {
            throw new ImportException("The manifest is not a JSON object.");
        }
        PackFormat format = detect(root);
        if (format == PackFormat.MODRINTH) {
            return ModrinthIndexParser.parse(root);
        } else if (format == PackFormat.CURSEFORGE) {
            return CurseForgeManifestParser.parse(root);
        }
        throw new ImportException("Unrecognized pack: not a CurseForge manifest.json or Modrinth modrinth.index.json.");
    }

    static String text(JsonNode node, String field) throws ImportException {
        JsonNode value = node.get(field);
        if (value == null || !value.isTextual() || value.asText().trim().isEmpty()) {
            throw new ImportException("Manifest is missing '" + field + "'.");
        }
        return value.asText();
    }

    static String optText(JsonNode node, String field) {
        JsonNode value = node.get(field);
        return value != null && value.isTextual() ? value.asText() : "";
    }
}
