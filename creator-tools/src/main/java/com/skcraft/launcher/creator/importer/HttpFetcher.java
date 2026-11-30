package com.skcraft.launcher.creator.importer;

import com.skcraft.launcher.util.HttpRequest;

import java.io.File;
import java.io.IOException;

/** Downloads over HTTP; a seam so tests need no network. */
public interface HttpFetcher {

    /**
     * @param url the URL
     * @return the response body as text
     * @throws IOException on HTTP failure
     * @throws InterruptedException if cancelled
     */
    String getText(String url) throws IOException, InterruptedException;

    /**
     * Downloads a file; the destination's folder is created.
     *
     * @param url the URL
     * @param dest where to save it
     * @throws IOException on HTTP failure
     * @throws InterruptedException if cancelled
     */
    void download(String url, File dest) throws IOException, InterruptedException;

    /** Real HTTP using the launcher's {@link HttpRequest}. */
    HttpFetcher DEFAULT = new HttpFetcher() {
        @Override
        public String getText(String url) throws IOException, InterruptedException {
            try (HttpRequest request = HttpRequest.get(HttpRequest.url(url))) {
                request.header("User-Agent", "SKCraft-Creator-Tools-Importer").execute().expectResponseCode(200);
                return request.returnContent().asString("UTF-8");
            }
        }

        @Override
        public void download(String url, File dest) throws IOException, InterruptedException {
            File dir = dest.getParentFile();
            if (dir != null && !dir.isDirectory() && !dir.mkdirs()) {
                throw new IOException("Cannot create " + dir);
            }
            try (HttpRequest request = HttpRequest.get(HttpRequest.url(url))) {
                request.header("User-Agent", "SKCraft-Creator-Tools-Importer").execute().expectResponseCode(200)
                        .saveContent(dest);
            }
        }
    };
}
