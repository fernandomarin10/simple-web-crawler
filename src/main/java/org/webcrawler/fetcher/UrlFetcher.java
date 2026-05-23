package org.webcrawler.fetcher;

import java.net.URI;

public interface UrlFetcher {
    FetchResult fetch(URI uri) throws FetchException;
}
