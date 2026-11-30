package com.skcraft.launcher.creator.branding.packages;

import java.io.IOException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.nio.file.attribute.PosixFilePermission;
import java.util.ArrayList;
import java.util.List;

/** Reads an installed Java runtime from disk and lists it as package entries under {@code <folder>/java/}. */
public final class RuntimeTree {

    private RuntimeTree() {
    }

    /**
     * Walk a runtime root.
     *
     * @param runtimeRoot the runtime root (has {@code bin/})
     * @param folder package folder name
     * @param keepSymlinks true to store symlinks as links (tar), false to store a copy of the file they point at
     *        (zip, where Windows cannot use symlinks); links to directories are dropped when not kept
     * @return entries in walk order, directories before their contents
     * @throws IOException on disk errors
     */
    public static List<PackageEntry> entries(Path runtimeRoot, String folder, boolean keepSymlinks)
            throws IOException {
        final String base = folder + "/" + PackageLayout.JAVA_DIR;
        final List<PackageEntry> out = new ArrayList<>();
        final Path root = runtimeRoot;
        out.add(PackageEntry.directory(base + "/"));
        Files.walkFileTree(root, new SimpleFileVisitor<Path>() {
            @Override
            public FileVisitResult preVisitDirectory(Path dir, BasicFileAttributes attrs) {
                if (!dir.equals(root)) {
                    out.add(PackageEntry.directory(base + "/" + relative(root, dir) + "/"));
                }
                return FileVisitResult.CONTINUE;
            }

            @Override
            public FileVisitResult visitFile(Path file, BasicFileAttributes attrs) throws IOException {
                String path = base + "/" + relative(root, file);
                if (attrs.isSymbolicLink()) {
                    addLink(out, file, path, keepSymlinks);
                } else {
                    out.add(PackageEntry.file(path, file.toFile(), isExecutable(file)));
                }
                return FileVisitResult.CONTINUE;
            }
        });
        return out;
    }

    private static void addLink(List<PackageEntry> out, Path file, String path, boolean keep) throws IOException {
        if (keep) {
            out.add(PackageEntry.symlink(path, Files.readSymbolicLink(file).toString().replace('\\', '/')));
        } else if (Files.isRegularFile(file)) {
            out.add(PackageEntry.file(path, file.toFile(), isExecutable(file)));
        }
    }

    private static String relative(Path root, Path file) {
        return root.relativize(file).toString().replace('\\', '/');
    }

    private static boolean isExecutable(Path file) {
        try {
            return Files.getPosixFilePermissions(file).contains(PosixFilePermission.OWNER_EXECUTE);
        } catch (IOException | UnsupportedOperationException e) {
            return Files.isExecutable(file);
        }
    }
}
