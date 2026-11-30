package com.skcraft.launcher.fancy;

import com.skcraft.launcher.util.HttpRequest;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.net.URL;

/** Downloads card pictures with the launcher's {@link HttpRequest}, http/https only, at most 8 MB. */
final class HttpCardFetcher implements CardFetcher {

    static final int MAX_BYTES = 8 * 1024 * 1024;

    @Override
    public byte[] fetch(URL url) throws IOException {
        String protocol = url.getProtocol();
        if (!"http".equalsIgnoreCase(protocol) && !"https".equalsIgnoreCase(protocol)) {
            throw new IOException("Not an http(s) address: " + url);
        }
        HttpRequest request = HttpRequest.get(url).execute();
        try {
            if (request.getResponseCode() == 404) {
                return null;
            }
            request.expectResponseCode(200);
            ByteArrayOutputStream out = new ByteArrayOutputStream();
            request.saveContent(new CappedStream(out));
            return out.toByteArray();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IOException("Interrupted", e);
        } finally {
            request.close();
        }
    }

    /** Fails once more than {@link #MAX_BYTES} have been written. */
    private static final class CappedStream extends OutputStream {
        private final OutputStream target;
        private int written;

        CappedStream(OutputStream target) {
            this.target = target;
        }

        @Override
        public void write(int b) throws IOException {
            count(1);
            target.write(b);
        }

        @Override
        public void write(byte[] b, int off, int len) throws IOException {
            count(len);
            target.write(b, off, len);
        }

        private void count(int n) throws IOException {
            written += n;
            if (written > MAX_BYTES) {
                throw new IOException("Card image is larger than " + MAX_BYTES + " bytes");
            }
        }
    }
}
