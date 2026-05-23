package org.webcrawler.crawler;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.net.URI;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class WebCrawlerTest {

    @Mock
    private CrawlerWorker worker;
    private ExecutorService executor;
    private WebCrawler crawler;

    @BeforeEach
    void setUp() {
        executor = Executors.newSingleThreadExecutor();
        crawler = new WebCrawler(worker, executor, 10);
    }

    @AfterEach
    void tearDown() {
        executor.shutdownNow();
    }

    @Test
    void shouldCrawlDiscoverLinks() {
        // Given
        URI start = URI.create("https://domain.example.com");
        URI about = URI.create("https://domain.example.com/about");

        CrawlResult startResult = new CrawlResult(start, 200, List.of(about), true);
        CrawlResult aboutResult = new CrawlResult(about, 200, List.of(), true);

        when(worker.crawl(start)).thenReturn(startResult);
        when(worker.crawl(about)).thenReturn(aboutResult);

        // When
        crawler.crawl(start);

        // Then
        verify(worker).crawl(start);
        verify(worker).crawl(about);
    }

    @Test
    void shouldNotVisitSameUrlTwice() {
        // Given
        URI start = URI.create("https://domain.example.com");
        URI about = URI.create("https://domain.example.com/about");

        CrawlResult startResult = new CrawlResult(start, 200, List.of(about, about), true);
        CrawlResult aboutResult = new CrawlResult(about, 200, List.of(), true);

        when(worker.crawl(start)).thenReturn(startResult);
        when(worker.crawl(about)).thenReturn(aboutResult);

        // When
        crawler.crawl(start);

        // Then
        verify(worker, times(1)).crawl(about);
    }

    @Test
    void shouldContinueWhenWorkerReturnsFailure() {
        // Given
        URI start = URI.create("https://domain.example.com");
        CrawlResult failed = new CrawlResult(start, 500, List.of(), false);

        when(worker.crawl(start)).thenReturn(failed);

        // When
        crawler.crawl(start);

        // Then
        verify(worker).crawl(start);
    }

    @Test
    void shouldFinishWhenNoLinksAreDiscovered() {
        // Given
        URI start = URI.create("https://domain.example.com");
        CrawlResult result = new CrawlResult(start, 200, List.of(), true);

        when(worker.crawl(start)).thenReturn(result);

        // When
        crawler.crawl(start);

        // Then
        verify(worker).crawl(start);
    }

    @Test
    void shouldHandleCircularLinksWithoutInfiniteLoop() {
        // Given
        URI aUri = URI.create("https://domain.example.com/a");
        URI bUri = URI.create("https://domain.example.com/b");

        when(worker.crawl(aUri)).thenReturn(new CrawlResult(aUri, 200, List.of(bUri), true));
        when(worker.crawl(bUri)).thenReturn(new CrawlResult(bUri, 200, List.of(aUri), true));

        // When
        crawler.crawl(aUri);

        // Then
        verify(worker, times(1)).crawl(aUri);
        verify(worker, times(1)).crawl(bUri);
    }
}