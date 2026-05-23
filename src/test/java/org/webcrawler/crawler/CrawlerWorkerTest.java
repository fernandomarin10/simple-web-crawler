package org.webcrawler.crawler;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.webcrawler.fetcher.FetchResult;
import org.webcrawler.fetcher.UrlFetcher;
import org.webcrawler.parser.HtmlExtractor;

import java.net.URI;
import java.util.List;

import static org.assertj.core.api.AssertionsForInterfaceTypes.assertThat;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;


@ExtendWith(MockitoExtension.class)
class CrawlerWorkerTest {

    @Mock
    private UrlFetcher fetcher;
    @Mock
    private HtmlExtractor extractor;
    private CrawlerWorker worker;

    @BeforeEach
    void setUp() {
        worker = new CrawlerWorker(
                fetcher,
                extractor,
                "domain.example.com"
        );
    }

    @Test
    void shouldReturnDiscoveredLinksForSuccessfulHtmlResponse() {
        // Given
        URI uri = URI.create("https://domain.example.com");
        FetchResult fetchResult = new FetchResult(
                uri,
                200,
                """
                    <html>
                        <body>
                            <a href="/about">About</a>
                            <a href="/contact">Contact</a>
                        </body>
                    </html>
                """,
                "text/html"
                );
        List<URI> extractedLinks = List.of(
                URI.create("https://domain.example.com/about"),
                URI.create("https://domain.example.com/contact"));

        when(fetcher.fetch(uri)).thenReturn(fetchResult);
        when(extractor.extractLinks(fetchResult.body(), uri)).thenReturn(extractedLinks);

        // When
        CrawlResult result = worker.crawl(uri);

        // Then
        assertEquals(URI.create("https://domain.example.com"), result.uri());
        assertEquals(200, result.statusCode());
        assertTrue(result.success());
        assertThat(result.discoveredLinks()).containsExactlyInAnyOrder(
                URI.create("https://domain.example.com/about"),
                URI.create("https://domain.example.com/contact")
        );
        verify(fetcher).fetch(uri);
        verify(extractor).extractLinks(fetchResult.body(), uri);
    }

    @Test
    void shouldReturnFailureWhenResponseIsNotSuccessful() {
        // Given
        URI uri = URI.create("https://domain.example.com");

        FetchResult fetchResult =
                new FetchResult(
                        uri,
                        404,
                        "",
                        "text/html"
                );

        when(fetcher.fetch(uri)).thenReturn(fetchResult);

        // When
        CrawlResult result = worker.crawl(uri);

        // Then
        assertFalse(result.success());
        assertEquals(URI.create("https://domain.example.com"), result.uri());
        assertEquals(404, result.statusCode());
        assertTrue(result.discoveredLinks().isEmpty());
        verifyNoInteractions(extractor);
    }


    @Test
    void shouldSkipParsingForNonHtmlContent() {
        // Given
        URI uri = URI.create("https://domain.example.com/file.pdf");

        FetchResult fetchResult = new FetchResult(
                uri,
                200,
                "pdf-content",
                "application/pdf"
        );
        when(fetcher.fetch(uri)).thenReturn(fetchResult);

        // When
        CrawlResult result = worker.crawl(uri);

        // Then
        assertTrue(result.success());
        assertTrue(result.discoveredLinks().isEmpty());
        verifyNoInteractions(extractor);
    }

    @Test
    void shouldFilterOutExternalDomains() {
        // Given
        URI uri = URI.create("https://domain.example.com");
        FetchResult fetchResult =
                new FetchResult(
                        uri,
                        200,
                        "<html></html>",
                        "text/html"
                );
        List<URI> extractedLinks =
                List.of(
                        URI.create("https://domain.example.com/about"),
                        URI.create("https://google.com"),
                        URI.create("https://api.domain.example.com")
                );

        when(fetcher.fetch(uri)).thenReturn(fetchResult);
        when(extractor.extractLinks(fetchResult.body(), uri)).thenReturn(extractedLinks);

        // When
        CrawlResult result = worker.crawl(uri);

        // Then
        assertThat(result.discoveredLinks()).containsExactlyInAnyOrder(
                URI.create("https://domain.example.com/about")
        );
    }

    @Test
    void shouldReturnFailureWhenFetcherThrowsException() {
        // Given
        URI uri = URI.create("https://domain.example.com");

        when(fetcher.fetch(uri))
                .thenThrow(
                        new RuntimeException("Error")
                );

        // When
        CrawlResult result = worker.crawl(uri);

        // Then
        assertFalse(result.success());
        assertEquals(500, result.statusCode());
    }

    @Test
    void shouldReturnFailureWhenExtractorThrowsException() {
        // Given
        URI uri = URI.create("https://domain.example.com");
        FetchResult fetchResult =
                new FetchResult(
                        uri,
                        200,
                        "<html></html>",
                        "text/html"
                );
        when(fetcher.fetch(uri)).thenReturn(fetchResult);
        when(extractor.extractLinks(anyString(), eq(uri))).thenThrow(new RuntimeException("Parse error"));

        // When
        CrawlResult result = worker.crawl(uri);

        // Then
        assertFalse(result.success());
        assertEquals(500, result.statusCode());
    }
}