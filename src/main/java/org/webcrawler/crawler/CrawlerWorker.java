package org.webcrawler.crawler;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.webcrawler.fetcher.FetchResult;
import org.webcrawler.fetcher.UrlFetcher;
import org.webcrawler.parser.HtmlExtractor;

import java.net.URI;
import java.util.List;

public class CrawlerWorker {

    private static final Logger log = LoggerFactory.getLogger(CrawlerWorker.class);

    private final UrlFetcher fetcher;
    private final HtmlExtractor extractor;
    private final String domain;

    public CrawlerWorker(
            UrlFetcher fetcher,
            HtmlExtractor extractor,
            String domain
    ) {
        this.fetcher = fetcher;
        this.extractor = extractor;
        this.domain = domain;
    }

    public CrawlResult crawl(URI uri) {
        try {
            FetchResult result = fetcher.fetch(uri);
            log.info("Visited {} [{}]", uri, result.statusCode());

            if (!result.isSuccess()) {
                return new CrawlResult(uri, result.statusCode(), List.of(), false);
            }

            if (!result.isHtml()) {
                return new CrawlResult(uri, result.statusCode(), List.of(), true);
            }

            List<URI> discoveredLinks = extractor.extractLinks(result.body(), uri);

            List<URI> filteredLinks = discoveredLinks.stream()
                            .filter(this::isSameDomain)
                            .toList();

            return new CrawlResult(uri, result.statusCode(), filteredLinks, true);

        } catch (Exception e) {
            log.error("Failed to crawl {}", uri, e);
            return new CrawlResult(uri, 500, List.of(), false);
        }
    }

    private boolean isSameDomain(URI uri) {
        return domain.equalsIgnoreCase(uri.getHost());
    }
}