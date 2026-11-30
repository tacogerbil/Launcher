package com.skcraft.launcher.creator.branding;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.skcraft.concurrency.ProgressObservable;
import com.skcraft.launcher.creator.branding.packages.JavaPackager;
import com.skcraft.launcher.creator.model.swing.ListingType;
import org.apache.commons.io.IOUtils;

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;

/**
 * Builds the branded launcher and bootstrap jars and the web files that go with them (latest.json, and starter
 * news.html / packages.php if missing). Run it off the Swing thread.
 */
public class LauncherBuilder implements Callable<BuildResult>, ProgressObservable {

    private static final ObjectMapper MAPPER = new ObjectMapper().enable(SerializationFeature.INDENT_OUTPUT);
    private static final DateTimeFormatter BACKUP_STAMP = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");

    private final BrandingProfile rawProfile;
    private final BrandingSettings settings;
    private final File uploadDir;
    private final ListingType listingType;
    private final Map<String, byte[]> overrides;
    private final Function<LauncherStyle, Templates> templatesFor;
    private final Supplier<LocalDateTime> clock;
    private final JavaPackager packager;
    private volatile String status = "Starting...";

    public LauncherBuilder(BrandingProfile profile, BrandingSettings settings, File uploadDir,
            ListingType listingType, Map<String, byte[]> overrides, Function<LauncherStyle, Templates> templatesFor,
            Supplier<LocalDateTime> clock) {
        this(profile, settings, uploadDir, listingType, overrides, templatesFor, clock, null);
    }

    /** As above, and also builds the Java-included packages the profile asks for (packager may be null: none). */
    public LauncherBuilder(BrandingProfile profile, BrandingSettings settings, File uploadDir,
            ListingType listingType, Map<String, byte[]> overrides, Function<LauncherStyle, Templates> templatesFor,
            Supplier<LocalDateTime> clock, JavaPackager packager) {
        this.packager = packager;
        this.rawProfile = profile;
        this.settings = settings;
        this.uploadDir = uploadDir;
        this.listingType = listingType;
        this.overrides = overrides;
        this.templatesFor = templatesFor;
        this.clock = clock;
    }

    @Override
    public BuildResult call() throws IOException, BrandingException {
        BrandingProfile profile = BrandingPlan.validate(rawProfile);
        LocalDateTime now = clock.get();
        String version = profile.getVersion().isEmpty() ? VersionStamp.at(now) : profile.getVersion();
        String uploadUrl = BrandingUrls.uploadUrl(profile, settings, uploadDir);
        List<String> log = new ArrayList<>();
        List<EditionResult> results = new ArrayList<>();
        for (Edition edition : Edition.of(profile)) {
            status = "Building " + edition.getStyle().getLabel() + " edition...";
            EditionResult result = buildEdition(profile, edition, version, uploadUrl, now, log);
            results.add(result);
            if (packager != null) {
                packager.build(profile, edition, result.getBootstrapJar(), result.getBootstrapJar().getParentFile(),
                        now, log, text -> status = text);
            }
        }
        status = "Writing web files...";
        writeWebFiles(profile, results, version, log);
        return new BuildResult(version, results, log);
    }

    private EditionResult buildEdition(BrandingProfile profile, Edition edition, String version, String uploadUrl,
            LocalDateTime now, List<String> log) throws IOException, BrandingException {
        Templates templates = templatesFor.apply(edition.getStyle());
        File launchersDir = new File(settings.effectiveLaunchersDir());
        File launcherJar = new File(launchersDir, edition.launcherJarName(profile.getJarName()));
        File bootstrapJar = new File(launchersDir, edition.bootstrapJarName(profile.getJarName()));
        File webRoot = new File(settings.getWebRoot());
        String launcherUrl = BrandingUrls.publicUrl(settings.getSiteUrl(), webRoot, launcherJar);
        String bootstrapUrl = BrandingUrls.publicUrl(settings.getSiteUrl(), webRoot, bootstrapJar);

        Map<String, UnaryOperator<byte[]>> launcherEdits = BrandingPlan.launcherEdits(profile, edition, uploadUrl,
                listingType.getFilename(), version, names(templates.getLauncherJar()), overrides);
        Map<String, UnaryOperator<byte[]>> bootstrapEdits = BrandingPlan.bootstrapEdits(profile, edition, uploadUrl,
                names(templates.getBootstrapJar()), overrides);
        writeJar(templates.getLauncherJar(), launcherEdits, launcherJar, now, log);
        writeJar(templates.getBootstrapJar(), bootstrapEdits, bootstrapJar, now, log);
        return new EditionResult(edition, launcherJar, bootstrapJar, launcherUrl, bootstrapUrl);
    }

    private static Set<String> names(JarSource source) throws IOException {
        try (InputStream in = source.open()) {
            return JarPatcher.entryNames(in);
        }
    }

    private void writeJar(JarSource template, Map<String, UnaryOperator<byte[]>> edits, File target,
            LocalDateTime now, List<String> log) throws IOException, BrandingException {
        File dir = target.getParentFile();
        if (!dir.isDirectory() && !dir.mkdirs()) {
            throw new IOException("Cannot create " + dir);
        }
        File temp = new File(dir, target.getName() + ".tmp");
        try (InputStream in = template.open(); OutputStream out = Files.newOutputStream(temp.toPath())) {
            JarPatcher.patch(in, out, edits);
        } catch (IOException | BrandingException | RuntimeException e) {
            temp.delete();
            throw e;
        }
        if (target.exists()) {
            File old = new File(new File(dir, "old"), target.getName().replaceAll("\\.jar$", "")
                    + "-" + BACKUP_STAMP.format(now) + ".jar");
            old.getParentFile().mkdirs();
            Files.move(target.toPath(), old.toPath(), StandardCopyOption.REPLACE_EXISTING);
            log.add("Backed up old " + target.getName() + " to " + old);
        }
        Files.move(temp.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING);
        log.add("Wrote " + target);
    }

    private void writeWebFiles(BrandingProfile profile, List<EditionResult> results, String version,
            List<String> log)
            throws IOException {
        if (!uploadDir.isDirectory() && !uploadDir.mkdirs()) {
            throw new IOException("Cannot create " + uploadDir);
        }
        for (EditionResult result : results) {
            Map<String, Object> latest = new LinkedHashMap<>();
            latest.put("version", version);
            latest.put("url", result.getLauncherUrl());
            File latestFile = new File(uploadDir, result.getEdition().latestFileName());
            MAPPER.writeValue(latestFile, latest);
            log.add("Wrote " + latestFile);
        }

        File news = new File(uploadDir, "news.html");
        if (writeIfMissing(news, StarterFiles.newsHtml(profile.getDisplayName()).getBytes(StandardCharsets.UTF_8))) {
            log.add("Wrote " + news + " (starter page)");
        } else {
            log.add("Kept existing " + news);
        }
        if (listingType == ListingType.PHP) {
            File php = new File(uploadDir, "packages.php");
            byte[] sample;
            try (InputStream in = templatesFor.apply(results.get(0).getEdition().getStyle()).getPackagesPhp().open()) {
                sample = IOUtils.toByteArray(in);
            }
            log.add(writeIfMissing(php, sample) ? "Wrote " + php : "Kept existing " + php);
        }
    }

    private static boolean writeIfMissing(File file, byte[] data) throws IOException {
        if (file.exists()) {
            return false;
        }
        Files.write(file.toPath(), data);
        return true;
    }

    @Override
    public double getProgress() {
        return -1;
    }

    @Override
    public String getStatus() {
        return status;
    }
}
