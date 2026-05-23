package org.webcrawler.fetcher;

import java.net.URI;

public record FetchResult(
        URI uri,
        int statusCode,
        String body,
        String contentType
) {

    public boolean isSuccess() {
        return statusCode >= 200 && statusCode < 300;
    }

    public boolean isHtml() {
        return contentType != null
                && contentType.contains("text/html");
    }
}
