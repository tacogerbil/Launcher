package com.skcraft.launcher.creator.importer;

import lombok.Value;

/**
 * A project/file id pair from a CurseForge manifest that still has to be resolved via the API.
 */
@Value
public class CurseRef {
    long projectId;
    long fileId;
    boolean required;
}
