package com.skcraft.launcher.fancy;

import java.io.IOException;
import java.net.URL;

/** Downloads one card picture. Kept as an interface so tests can use a fake and never touch the network. */
interface CardFetcher {

    /**
     * Downloads a card picture.
     *
     * @param url the picture's address
     * @return the file's bytes, or null if the server has no card (HTTP 404)
     * @throws IOException on any other failure
     */
    byte[] fetch(URL url) throws IOException;
}
