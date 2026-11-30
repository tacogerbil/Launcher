package com.skcraft.launcher.creator.importer;

import com.fasterxml.jackson.databind.JsonNode;

import java.io.IOException;
import java.util.List;

/**
 * The CurseForge API calls needed to resolve a manifest and find its server pack. Each returns the "data" node
 * of the response.
 */
public interface CurseForgeApi {

    /**
     * POST /v1/mods/files.
     *
     * @param fileIds the file ids
     * @return array of file objects
     * @throws IOException on HTTP failure
     */
    JsonNode getFiles(List<Long> fileIds) throws IOException;

    /**
     * POST /v1/mods.
     *
     * @param modIds the mod ids
     * @return array of mod objects
     * @throws IOException on HTTP failure
     */
    JsonNode getMods(List<Long> modIds) throws IOException;

    /**
     * GET /v1/mods/search for modpacks (game 432, class 4471).
     *
     * @param searchFilter the text to search for
     * @return array of mod objects (each with latestFiles)
     * @throws IOException on HTTP failure
     */
    JsonNode searchModpacks(String searchFilter) throws IOException;

    /**
     * GET /v1/mods/{modId}/files.
     *
     * @param modId the project id
     * @param index zero-based offset of the first file
     * @param pageSize maximum number of files
     * @return array of file objects
     * @throws IOException on HTTP failure
     */
    JsonNode getModFiles(long modId, int index, int pageSize) throws IOException;

    /**
     * GET /v1/mods/{modId}/files/{fileId}.
     *
     * @param modId the project id
     * @param fileId the file id
     * @return the file object
     * @throws IOException on HTTP failure
     */
    JsonNode getFile(long modId, long fileId) throws IOException;
}
