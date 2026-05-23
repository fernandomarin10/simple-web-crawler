package org.webcrawler.parser;

import org.junit.jupiter.api.Test;

import java.net.URI;
import java.util.List;

import static org.assertj.core.api.AssertionsForInterfaceTypes.assertThat;

class JsoupHtmlExtractorTest {

    private final HtmlExtractor htmlExtractor = new JsoupHtmlExtractor();

    @Test
    void shouldExtractAndAbsolutizeValidLinks() throws Exception {
        // Given
        URI baseUri = new URI("https://domain.example.com/home");
        String html = """
        <html>
            <body>
                <a href="https://domain.example.com/about">About</a>
                <a href="/prices">Prices</a>
                <a href="contact.html">Contact</a>
            </body>
        </html>
        """;

        // When
        List<URI> result = htmlExtractor.extractLinks(html, baseUri);

        // Then
        assertThat(result).containsExactlyInAnyOrder(
                new URI("https://domain.example.com/about"),
                new URI("https://domain.example.com/prices"),
                new URI("https://domain.example.com/contact.html")
        );
    }

    @Test
    void shouldReturnEmptyListWhenNoLinksFound() throws Exception {
        // Given
        URI baseUri = new URI("https://domain.example.com");
        String html = "<html><body><h1>Title</h1><a name='name'>No href here</a></body></html>";

        // When
        List<URI> result = htmlExtractor.extractLinks(html, baseUri);

        // Then
        assertThat(result).isEmpty();
    }

    @Test
    void shouldRemoveFragmentsFromUrls() throws Exception {
        // Given
        URI baseUri = new URI("https://domain.example.com");
        String html = "<a href='https://domain.example.com/faq#about'>FAQ About</a>";

        // When
        List<URI> result = htmlExtractor.extractLinks(html, baseUri);

        // Then
        assertThat(result).containsExactly(new URI("https://domain.example.com/faq"));
    }

    @Test
    void shouldRemoveFinalSlashForConsistency() throws Exception {
        // Given
        URI baseUri = new URI("https://domain.example.com");
        String html = """
        <a href="https://domain.example.com/about/">With Slash</a>
        <a href="https://domain.example.com/about">Without Slash</a>
        """;

        // When
        List<URI> result = htmlExtractor.extractLinks(html, baseUri);

        // Then
        assertThat(result).containsExactly(
                new URI("https://domain.example.com/about"),
                new URI("https://domain.example.com/about")
        );
    }

    @Test
    void shouldReturnDuplicateLinksWhenTheyExistInHtml() throws Exception {
        // Given
        URI baseUri = new URI("https://domain.example.com");
        String html = """
        <a href="/terms">Terms</a>
        <a href="/terms">Terms again</a>
        """;

        // When
        List<URI> result = htmlExtractor.extractLinks(html, baseUri);

        // Then
        assertThat(result).hasSize(2);
        assertThat(result.get(0)).isEqualTo(result.get(1));
    }

    @Test
    void shouldIgnoreNonHttpSchemes() throws Exception {
        // Given
        URI baseUri = new URI("https://domain.example.com");
        String html = """
        <a href="javascript:void(0)">Do nothing</a>
        <a href="mailto:support@example.com">Email us</a>
        <a href="tel:+34000000000">Call us</a>
        """;

        // When
        List<URI> result = htmlExtractor.extractLinks(html, baseUri);

        // Then
        assertThat(result).isEmpty();
    }

    @Test
    void shouldNormalizeCapitalLetters() throws Exception {
        // Given
        URI baseUri = new URI("https://domain.example.com");
        String html = "<a href='HTTP://DOMAIN.example.com/about'>Capitalized URL</a>";

        // When
        List<URI> result = htmlExtractor.extractLinks(html, baseUri);

        // Then
        assertThat(result).containsExactly(new URI("http://domain.example.com/about"));
    }

    @Test
    void shouldExtractAndNormalizeUrlsWithExplicitPorts() throws Exception {
        // Given
        URI baseUri = new URI("https://domain.example.com:1234/home");
        String html = """
        <html>
            <body>
                <a href="https://domain.example.com:1234/dashboard">Dashboard</a>
                <a href="/profile">Profile</a>
                <a href="https://domain.example.com:1234/settings/#privacy">Settings</a>
            </body>
        </html>
        """;

        // When
        List<URI> result = htmlExtractor.extractLinks(html, baseUri);

        // Then
        assertThat(result).containsExactlyInAnyOrder(
                new URI("https://domain.example.com:1234/dashboard"),
                new URI("https://domain.example.com:1234/profile"),
                new URI("https://domain.example.com:1234/settings")
        );
    }

    @Test
    void shouldIgnoreBlankOrMissingHrefAttributes() throws Exception {
        // Given
        URI baseUri = new URI("https://domain.example.com/home");
        String html = """
        <html>
            <body>
                <a href="">Empty Link</a>
                <a href="   ">Blank Link</a>
                <a>Missing Href Link</a>
                <a href="/valid">Valid Link</a>
            </body>
        </html>
        """;

        // When
        List<URI> result = htmlExtractor.extractLinks(html, baseUri);

        // Then
        assertThat(result).containsExactly(new URI("https://domain.example.com/valid"));
    }
}