package org.webcrawler.fetcher;

import java.net.URI;

public class FetchException extends RuntimeException {

    private final URI uri;

    public FetchException(URI uri, Throwable cause) {
        super("Failed to fetch URL: " + uri, cause);
        this.uri = uri;
    }

    public URI getUri() {
        return uri;
    }
}
