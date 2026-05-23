package org.webcrawler.crawler;

import java.net.URI;
import java.util.List;

public record CrawlResult (
        URI uri,
        int statusCode,
        List<URI> discoveredLinks,
        boolean success
) {
}