package org.webcrawler.fetcher;

import mockwebserver3.MockResponse;
import mockwebserver3.MockWebServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.time.Duration;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;

class HttpClientUrlFetcherTest {

    private MockWebServer server;

    @BeforeEach
    void setUp() throws IOException {
        server = new MockWebServer();
        server.start();
    }

    @AfterEach
    void tearDown() throws IOException {
        server.close();
    }

    @Test
    void shouldFetchHtmlSuccessfully() {
        // Given
        server.enqueue(new MockResponse.Builder()
                .code(200)
                .addHeader("Content-Type", "text/html")
                .body("""
                    <html>
                        <body>Hello</body>
                    </html>
                    """)
                .build());

        HttpClient client = HttpClient.newHttpClient();
        UrlFetcher fetcher = new HttpClientUrlFetcher(client, Duration.ofSeconds(10));
        URI uri = server.url("/").uri();

        // When
        FetchResult result = fetcher.fetch(uri);

        // Then
        assertEquals(200, result.statusCode());
        assertTrue(result.isSuccess());
        assertEquals("text/html", result.contentType());
        assertTrue(result.isHtml());
        assertTrue(result.body().contains("Hello"));
    }

    @Test
    void shouldReturnServerErrorResponse() {
        // Given
        server.enqueue(new MockResponse.Builder()
                .code(500)
                .addHeader("Content-Type", "text/html")
                .body("""
                    <html>
                        <body>Internal Server Error</body>
                    </html>
                    """)
                .build());

        HttpClient client = HttpClient.newHttpClient();
        UrlFetcher fetcher = new HttpClientUrlFetcher(client, Duration.ofSeconds(10));
        URI uri = server.url("/").uri();

        // When
        FetchResult result = fetcher.fetch(uri);

        // Then
        assertEquals(500, result.statusCode());
        assertFalse(result.isSuccess());
        assertTrue(result.isHtml());
        assertTrue(result.body().contains("Internal Server Error"));
        assertEquals("text/html", result.contentType());
    }

    @Test
    void shouldHandleMissingContentType() {
        // Given
        server.enqueue(new MockResponse.Builder()
                .code(200)
                .body("""
                    <html>
                        <body>Hello</body>
                    </html>
                    """)
                .build());

        HttpClient client = HttpClient.newHttpClient();
        UrlFetcher fetcher = new HttpClientUrlFetcher(client, Duration.ofSeconds(10));
        URI uri = server.url("/").uri();

        // When
        FetchResult result = fetcher.fetch(uri);

        // Then
        assertEquals(200, result.statusCode());
        assertNull(result.contentType());
        assertFalse(result.isHtml());
        assertTrue(result.body().contains("Hello"));
    }

    @Test
    void shouldRecognizeHtmlWithCharset() {
        // Given
        server.enqueue(new MockResponse.Builder()
                .code(200)
                .addHeader("Content-Type", "text/html; charset=UTF-8")
                .body("""
                    <html>
                        <body>Hello</body>
                    </html>
                    """)
                .build());

        HttpClient client = HttpClient.newHttpClient();
        UrlFetcher fetcher = new HttpClientUrlFetcher(client, Duration.ofSeconds(10));
        URI uri = server.url("/").uri();

        // When
        FetchResult result = fetcher.fetch(uri);

        // Then
        assertEquals(200, result.statusCode());
        assertEquals("text/html; charset=UTF-8", result.contentType());
        assertTrue(result.isHtml());
        assertTrue(result.body().contains("Hello"));
    }

    @Test
    void shouldHandleNoHtmlContentType() {
        // Given
        server.enqueue(new MockResponse.Builder()
                .code(200)
                .addHeader("Content-Type", "image/png")
                .body("not-really-a-png")
                .build());

        HttpClient client = HttpClient.newHttpClient();
        UrlFetcher fetcher = new HttpClientUrlFetcher(client, Duration.ofSeconds(10));
        URI uri = server.url("/image").uri();

        // When
        FetchResult result = fetcher.fetch(uri);

        // Then
        assertEquals(200, result.statusCode());
        assertEquals("image/png", result.contentType());
        assertFalse(result.isHtml());
        assertTrue(result.isSuccess());
    }

    @Test
    void shouldThrowFetchExceptionWhenServerDoesNotExist() {
        // Given
        HttpClient client = HttpClient.newHttpClient();
        UrlFetcher fetcher = new HttpClientUrlFetcher(client, Duration.ofSeconds(10));
        URI uri = URI.create("http://localhost:9999");

        // When / Then
        assertThrows(FetchException.class, () -> fetcher.fetch(uri));
    }

    @Test
    void shouldThrowFetchExceptionOnTimeout() {
        // Given
        server.enqueue(new MockResponse.Builder()
                .code(200)
                .body("timeout")
                .bodyDelay(200L,TimeUnit.MILLISECONDS)
                .build());

        HttpClient client = HttpClient.newHttpClient();
        UrlFetcher fetcher = new HttpClientUrlFetcher(client, Duration.ofMillis(1));
        URI uri = server.url("/").uri();

        // When / Then
        assertThrows(FetchException.class, () -> fetcher.fetch(uri));
    }

    @Test
    void shouldNotFollowRedirectsByDefault() {
        // Given
        server.enqueue(new MockResponse.Builder()
                .code(302)
                .addHeader("Location", "/redirected")
                .build());

        HttpClient client = HttpClient.newHttpClient();
        UrlFetcher fetcher = new HttpClientUrlFetcher(client, Duration.ofSeconds(10));
        URI uri = server.url("/").uri();

        // When
        FetchResult result = fetcher.fetch(uri);

        // Then
        assertEquals(302, result.statusCode());
        assertNull(result.contentType());
    }
}