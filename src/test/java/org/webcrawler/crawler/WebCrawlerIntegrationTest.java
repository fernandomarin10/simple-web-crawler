package org.webcrawler.crawler;

import mockwebserver3.MockResponse;
import mockwebserver3.MockWebServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.webcrawler.fetcher.HttpClientUrlFetcher;
import org.webcrawler.fetcher.UrlFetcher;
import org.webcrawler.parser.HtmlExtractor;
import org.webcrawler.parser.JsoupHtmlExtractor;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WebCrawlerIntegrationTest {

    private MockWebServer server;
    private WebCrawler crawler;

    @BeforeEach
    void setUp() throws IOException {
        server = new MockWebServer();
        server.start();

        HttpClient client = HttpClient.newHttpClient();
        UrlFetcher fetcher = new HttpClientUrlFetcher(client, Duration.ofSeconds(5));
        HtmlExtractor extractor = new JsoupHtmlExtractor();
        String domain = server.url("/").uri().getHost();
        CrawlerWorker worker = new CrawlerWorker(fetcher, extractor, domain);
        ExecutorService executor = Executors.newVirtualThreadPerTaskExecutor();
        crawler = new WebCrawler(worker, executor, 10);
    }

    @AfterEach
    void tearDown() throws IOException {
        server.close();
    }

    @Test
    void shouldCrawlLinkedPagesRecursively() {
        // Given
        server.enqueue(html("""
                <html>
                    <body>
                        <a href="/about">About</a>
                    </body>
                </html>
                """));

        server.enqueue(html("""
                <html>
                    <body>
                        <a href="/team">Team</a>
                    </body>
                </html>
                """));

        server.enqueue(html("<html></html>"));

        URI startUri = server.url("/").uri();

        // When
        crawler.crawl(startUri);

        // Then
        assertEquals(3, server.getRequestCount());
    }

    @Test
    void shouldNotRevisitAlreadyVisitedUrls() {
        // Given
        server.enqueue(html("""
                <html>
                    <body>
                        <a href="/b">B</a>
                    </body>
                </html>
                """));

        server.enqueue(html("""
                <html>
                    <body>
                        <a href="/">Home</a>
                    </body>
                </html>
                """));

        URI startUri = server.url("/").uri();

        // When
        crawler.crawl(startUri);

        // Then
        assertEquals(2, server.getRequestCount());
    }

    @Test
    void shouldIgnoreExternalDomains() {
        // Given
        server.enqueue(html("""
                <html>
                    <body>
                        <a href="https://google.com">
                            Google
                        </a>
                    </body>
                </html>
                """));

        URI startUri = server.url("/").uri();

        // When
        crawler.crawl(startUri);

        // Then
        assertEquals(1, server.getRequestCount());
    }

    @Test
    void shouldSkipNonHtmlResponses() {
        // Given
        server.enqueue(new MockResponse.Builder()
                .code(200)
                .addHeader("Content-Type", "application/pdf")
                .body("fake-pdf")
                .build());

        URI startUri = server.url("/file.pdf").uri();

        // When
        crawler.crawl(startUri);

        // Then
        assertEquals(1, server.getRequestCount());
    }

    @Test
    void shouldHandleMalformedHtmlGracefully() {
        // Given
        server.enqueue(html("""
                <html>
                    <body>
                        <a href="/about">About
                """));
        server.enqueue(html("<html></html>"));
        URI startUri = server.url("/").uri();

        // When
        crawler.crawl(startUri);

        // Then
        assertEquals(2, server.getRequestCount());
    }

    @Test
    void shouldProcessPagesConcurrently() {
        // Given
        server.enqueue(html("""
                <html>
                    <body>
                        <a href="/1">1</a>
                        <a href="/2">2</a>
                        <a href="/3">3</a>
                        <a href="/4">4</a>
                    </body>
                </html>
                """));

        for (int i = 0; i < 4; i++) {
            server.enqueue(new MockResponse.Builder()
                    .code(200)
                    .addHeader("Content-Type", "text/html")
                    .body("<html></html>")
                    .bodyDelay(1, TimeUnit.SECONDS)
                    .build());
        }

        URI startUri = server.url("/").uri();
        long start = System.currentTimeMillis();

        // When
        crawler.crawl(startUri);
        long duration = System.currentTimeMillis() - start;

        // Then
        assertTrue(duration < 4000);
        assertEquals(5, server.getRequestCount());
    }

    private MockResponse html(String body) {
        return new MockResponse.Builder()
                .code(200)
                .addHeader("Content-Type", "text/html")
                .body(body)
                .build();
    }
}