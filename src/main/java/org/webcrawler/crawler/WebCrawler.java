package org.webcrawler.crawler;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.net.URI;
import java.util.Set;
import java.util.concurrent.*;

public class WebCrawler {

    private static final Logger log = LoggerFactory.getLogger(WebCrawler.class);

    private final ExecutorService executor;
    private final Semaphore concurrencyLimiter;

    private final Phaser phaser = new Phaser(1);
    private final Set<URI> visitedUrls = ConcurrentHashMap.newKeySet();
    private final CrawlerWorker worker;

    public WebCrawler(
            CrawlerWorker worker,
            ExecutorService executor,
            int maxConcurrency
    ) {
        this.worker = worker;
        this.executor = executor;
        this.concurrencyLimiter = new Semaphore(maxConcurrency);
    }

    public void crawl(URI startUri) {
        log.info("Starting crawl at {}", startUri);
        submitIfNotVisited(startUri);
        phaser.arriveAndAwaitAdvance();
        shutdown();
        log.info("Crawl completed");
    }

    private void submitIfNotVisited(URI uri) {

        boolean isNew = visitedUrls.add(uri);

        if (!isNew) {
            return;
        }

        phaser.register();

        executor.submit(() -> {
            try {
                concurrencyLimiter.acquire();
                CrawlResult result = worker.crawl(uri);
                logResult(result);
                for (URI discoveredLink : result.discoveredLinks()) {
                    submitIfNotVisited(discoveredLink);
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                log.warn("Task interrupted for {}", uri);
            } finally {
                concurrencyLimiter.release();
                phaser.arriveAndDeregister();
            }
        });
    }

    private void logResult(CrawlResult result) {

        log.info(
                """
                URL: {}
                Status: {}
                Links found: {}
                """,
                result.uri(),
                result.statusCode(),
                result.discoveredLinks().size()
        );

        for (URI link : result.discoveredLinks()) {
            log.info(" -> {}", link);
        }
    }

    private void shutdown() {
        executor.shutdown();
        try {
            boolean terminated = executor.awaitTermination(10, TimeUnit.SECONDS);
            if (!terminated) {
                log.warn("Executor did not terminate gracefully");
                executor.shutdownNow();
            }

        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            executor.shutdownNow();
        }
    }
}
