package org.webcrawler.parser;

import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.ArrayList;
import java.util.List;

public class JsoupHtmlExtractor implements HtmlExtractor {

    @Override
    public List<URI> extractLinks(String html, URI baseUri) {

        Document document = Jsoup.parse(html, baseUri.toString());
        Elements links = document.select("a[href]");
        List<URI> extracted = new ArrayList<>();

        for (Element link : links) {
            String rawHref = link.attr("href");
            if (rawHref.isBlank()) {
                continue;
            }
            String href = link.attr("abs:href");
            if (href.isBlank()) {
                continue;
            }

            try {
                URI uri = URI.create(href);
                uri = normalize(uri);
                extracted.add(uri);
            } catch (IllegalArgumentException | URISyntaxException ignored) {
                // malformed URI
            }
        }

        return extracted;
    }

    private URI normalize(URI uri) throws URISyntaxException {

        String path = uri.getPath();
        if (path != null && path.endsWith("/") && path.length() > 1) {
            path = path.substring(0, path.length() - 1);
        }

        return new URI(
                uri.getScheme(),
                uri.getUserInfo(),
                uri.getHost(),
                uri.getPort(),
                path,
                uri.getQuery(),
                null
        );
    }
}
