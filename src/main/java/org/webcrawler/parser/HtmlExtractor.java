package org.webcrawler.parser;

import java.net.URI;
import java.util.List;

public interface HtmlExtractor {
    List<URI> extractLinks(String html, URI baseUri);
}
